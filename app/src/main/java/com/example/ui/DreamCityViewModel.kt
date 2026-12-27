package com.example.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.CloudDriver
import com.example.data.cloud.CloudMenuItem
import com.example.data.cloud.CloudOrder
import com.example.data.cloud.CloudOrderMessage
import com.example.data.cloud.CloudRestaurantConfig
import com.example.data.cloud.CloudTableMessage
import com.example.data.cloud.stableCloudLongId
import com.example.data.local.AppSettingsEntity
import com.example.data.local.DreamCityDatabase
import com.example.data.local.DriverEntity
import com.example.data.local.KitchenMessageEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.OrderEntity
import com.example.data.local.OrderMessageEntity
import com.example.data.local.StaffAccessRequestEntity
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
import com.example.util.AlertNotifier
import com.example.util.FormatAndJson
import com.example.util.ImageStorage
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
import java.security.SecureRandom
import java.util.Calendar

data class CartDisplayLine(
    val menuItem: MenuItemEntity,
    val quantity: Int
) {
    val lineTotal: Int get() = menuItem.price * quantity
}

class DreamCityViewModel(application: Application) : AndroidViewModel(application) {
    private val appCtx = application.applicationContext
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

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val toastMessage = _toastMessage.asSharedFlow()

    // Staff auth state
    private val _cashierLoggedIn = MutableStateFlow(false)
    val cashierLoggedIn: StateFlow<Boolean> = _cashierLoggedIn.asStateFlow()

    private val authPrefs = application.getSharedPreferences("dream_city_auth_session", Context.MODE_PRIVATE)
    private val _adminLoggedIn = MutableStateFlow(authPrefs.getBoolean("admin_pin_unlocked", false))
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

    val cartQuantities: StateFlow<Map<Int, Int>> = cartLines
        .map { lines -> lines.associate { it.menuItem.id to it.quantity } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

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

    private val _cloudDrivers = MutableStateFlow<List<CloudDriver>>(emptyList())
    val cloudDrivers: StateFlow<List<CloudDriver>> = _cloudDrivers.asStateFlow()

    private val _tableMsgDocIds = MutableStateFlow<Map<Long, String>>(emptyMap())
    fun resolveTableMsgDocId(localId: Long): String? = _tableMsgDocIds.value[localId]

    val accessRequests: StateFlow<List<StaffAccessRequestEntity>> = repo.staffAccessRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val staffPrefs = application.getSharedPreferences("dream_city_staff_session", Context.MODE_PRIVATE)
    private val _activeStaffRequestId = MutableStateFlow(staffPrefs.getLong("active_request_id", 0L))
    val activeStaffRequestId: StateFlow<Long> = _activeStaffRequestId.asStateFlow()

    val settings: StateFlow<AppSettingsEntity> = repo.settings
        .map { it ?: AppSettingsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsEntity())

    val themeMode: StateFlow<ThemeMode> = settings
        .map { ThemeMode.fromKey(it.themeMode) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.NIGHT)

    val offers: StateFlow<List<OfferItem>> = settings
        .map { FormatAndJson.parseOffers(it.offersJson) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val timeOffers: StateFlow<List<TimeOfferItem>> = settings
        .map { FormatAndJson.parseTimeOffers(it.timeOffersJson) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTimeOffers: StateFlow<List<TimeOfferItem>> = timeOffers
        .map { list ->
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            list.filter { hour in it.fromHour until it.toHour }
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
                .sorted()
                .map { it to (grouped[it]?.size ?: 0) }
            ordered + extra
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val popularItems: StateFlow<List<MenuItemEntity>> = menuItems
        .map { items -> items.filter { it.isPopular && it.isAvailable }.take(12) }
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

    private var notifSeq = 2000

    private val uiPrefs = application.getSharedPreferences("dream_city_customer_profile", Context.MODE_PRIVATE)
    private val _onboardingCompleted = MutableStateFlow(uiPrefs.getBoolean("onboarding_completed", false))
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    init {
        AlertNotifier.ensureChannels(application)
        viewModelScope.launch {
            repo.seedIfNeeded(application)
            // One-time migration to restore the original obsidian + champagne gold theme for existing installs
            if (!uiPrefs.getBoolean("v16_original_night_restored", false)) {
                val cur = db.settingsDao().getSettings()
                if (cur != null && cur.themeMode != "night") {
                    repo.updateSettings(cur.copy(themeMode = "night"))
                }
                uiPrefs.edit().putBoolean("v16_original_night_restored", true).apply()
            }
        }
    }

    fun completeOnboarding() {
        uiPrefs.edit().putBoolean("onboarding_completed", true).apply()
        _onboardingCompleted.value = true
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
        SmartCashierEngine.drinkFor(item, menuItems.value.filter { it.isAvailable })

    fun cycleTheme() {
        viewModelScope.launch {
            val s = settings.value
            val next = ThemeMode.fromKey(s.themeMode).next()
            repo.updateSettings(s.copy(themeMode = next.key))
        }
    }

    fun testAlertSound() {
        AlertNotifier.postNotification(
            context = appCtx,
            notificationId = notifSeq++,
            title = "اختبار التنبيه الصوتي",
            body = "التنبيهات الصوتية والاهتزاز تعمل بنجاح في مطاعم دريم سيتي",
            isMessage = false,
            openStaffApp = true,
            soundEnabled = true
        )
        viewModelScope.launch {
            _toastMessage.emit("تم تشغيل صوت التنبيه التجريبي")
        }
    }

    // Cart
    fun addToCart(item: MenuItemEntity) {
        addToCartWithQty(item, 1)
    }

    fun addToCartWithQty(item: MenuItemEntity, qty: Int) {
        val safeQty = qty.coerceAtLeast(1)
        viewModelScope.launch {
            if (!item.isAvailable) {
                _toastMessage.emit("عذراً، ${item.name} غير متوفر حالياً")
                return@launch
            }
            repo.addToCart(item.id, safeQty)
            _toastMessage.emit(
                if (safeQty == 1) "تمت الإضافة: ${item.name}"
                else "تمت إضافة $safeQty × ${item.name}"
            )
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

    fun reorderFromOrder(order: OrderEntity) {
        viewModelScope.launch {
            val parsed = FormatAndJson.parseOrderItems(order.itemsJson)
            val byName = menuItems.value.associateBy { it.name.trim().lowercase() }
            val matched = parsed.mapNotNull { line ->
                val found = byName[line.name.trim().lowercase()]
                    ?: menuItems.value.firstOrNull { it.name.contains(line.name.trim(), ignoreCase = true) }
                if (found != null && found.isAvailable) found.id to line.quantity.coerceAtLeast(1) else null
            }
            if (matched.isNotEmpty()) {
                repo.addBatchToCart(matched)
                _toastMessage.emit("تمت إعادة إضافة ${matched.size} أصناف إلى السلة")
            } else {
                _toastMessage.emit("تعذر العثور على الأصناف المتوفرة حالياً لهذا الطلب")
            }
        }
    }

    // Smart Picker
    fun runMoodSuggestion(mood: String) {
        _smartResult.value = SmartCashierEngine.buildCombo(mood, menuItems.value.filter { it.isAvailable })
    }

    fun runSmartMeal(budget: Int, peopleCount: Int, preference: String) {
        _smartResult.value = SmartCashierEngine.buildMeal(
            budget,
            peopleCount,
            preference,
            menuItems.value.filter { it.isAvailable }
        )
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

    fun sendOrderMessage(
        orderId: String,
        sender: String,
        channel: String,
        text: String,
        explicitId: Long = 0L,
        senderName: String = ""
    ) {
        viewModelScope.launch {
            repo.sendOrderMessage(orderId, sender, channel, text, explicitId, senderName)
            _toastMessage.emit("تم إرسال رسالتك")
        }
    }

    fun sendKitchenMessage(tableNumber: String, text: String, cloudDocId: String? = null) {
        viewModelScope.launch {
            val localId = if (!cloudDocId.isNullOrBlank()) {
                val id = stableCloudLongId(cloudDocId)
                _tableMsgDocIds.value = _tableMsgDocIds.value + (id to cloudDocId)
                id
            } else 0L
            repo.sendKitchenMessage(tableNumber, text, localId)
            _toastMessage.emit("تم إرسال رسالتك إلى الكاشير")
        }
    }

    fun replyKitchenMessage(message: KitchenMessageEntity, reply: String, repliedBy: String = "") {
        viewModelScope.launch {
            repo.replyKitchenMessage(message, reply, repliedBy)
            _toastMessage.emit("تم إرسال الرد للطاولة")
        }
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
        if (ok) {
            _adminLoggedIn.value = true
            authPrefs.edit().putBoolean("admin_pin_unlocked", true).apply()
        }
        return ok
    }

    fun logoutAdmin() {
        _adminLoggedIn.value = false
        authPrefs.edit().putBoolean("admin_pin_unlocked", false).apply()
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

    // Recovery Email OTP flow (local/offline-safe with email draft launcher)
    fun generatePinResetCode(emailInput: String, onResult: (code: String?, error: String?) -> Unit) {
        val savedEmail = settings.value.recoveryEmail.trim()
        if (savedEmail.isEmpty()) {
            onResult(null, "لم يتم تسجيل بريد إلكتروني للاستعادة بعد. أضفه من إعدادات الإدارة.")
            return
        }
        if (!savedEmail.equals(emailInput.trim(), ignoreCase = true)) {
            onResult(null, "البريد الإلكتروني غير مطابق للبريد المسجل في النظام")
            return
        }
        val code = (100000 + SecureRandom().nextInt(900000)).toString()
        val expires = System.currentTimeMillis() + 10 * 60_000L
        viewModelScope.launch {
            repo.updateSettings(settings.value.copy(resetCode = code, resetCodeExpiresAt = expires))
            onResult(code, null)
        }
    }

    fun resetPinWithCode(
        codeInput: String,
        newPin: String,
        target: String, // "admin" or "cashier"
        onResult: (String?) -> Unit
    ) {
        val s = settings.value
        val cleanCode = FormatAndJson.normalizeDigits(codeInput).trim()
        val cleanPin = FormatAndJson.normalizeDigits(newPin).trim()
        if (cleanPin.length < 4) {
            onResult("يجب أن يتكون الرمز الجديد من 4 أرقام على الأقل")
            return
        }
        if (s.resetCode.isEmpty() || System.currentTimeMillis() > s.resetCodeExpiresAt) {
            onResult("انتهت صلاحية رمز التحقق، اطلب رمزاً جديداً")
            return
        }
        if (cleanCode != s.resetCode) {
            onResult("رمز التحقق غير صحيح")
            return
        }
        viewModelScope.launch {
            val updated = if (target == "cashier") {
                s.copy(cashierPin = cleanPin, resetCode = "", resetCodeExpiresAt = 0L)
            } else {
                s.copy(adminPin = cleanPin, resetCode = "", resetCodeExpiresAt = 0L)
            }
            repo.updateSettings(updated)
            _toastMessage.emit("تم تحديث كلمة المرور بنجاح")
            onResult(null)
        }
    }

    // Cashier / Driver / Kitchen Actions
    fun updateOrderStage(orderId: String, stage: OrderStage) {
        viewModelScope.launch {
            repo.updateOrderStage(orderId, stage)
            _toastMessage.emit("تم تحديث حالة الطلب: ${stage.labelAr}")
        }
    }

    fun transferOrderToDriver(orderId: String, driverName: String, invoice: String, fee: Int, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val err = repo.transferOrderToDriver(orderId, driverName, invoice, fee)
            if (err == null) {
                _toastMessage.emit("تم تحويل الطلب للسائق $driverName")
            }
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

    fun deleteOrder(orderId: String) {
        viewModelScope.launch {
            repo.deleteOrder(orderId)
            _toastMessage.emit("تم حذف الطلب")
        }
    }

    fun clearClosedOrders() {
        viewModelScope.launch {
            repo.clearClosedOrders()
            _toastMessage.emit("تم مسح الطلبات المغلقة")
        }
    }

    private var initialCloudSyncDone = false

    fun syncCloudOrders(
        cloudOrders: List<CloudOrder>,
        notifyOnNew: Boolean = false,
        notifyOnStageChange: Boolean = false,
        openStaffApp: Boolean = false,
        openAdminApp: Boolean = false
    ) {
        viewModelScope.launch {
            val (newCount, stageUpdates) = repo.upsertOrdersFromCloud(cloudOrders)
            if (initialCloudSyncDone) {
                if (notifyOnNew && newCount > 0) {
                    AlertNotifier.postNotification(
                        context = appCtx,
                        notificationId = notifSeq++,
                        title = if (openAdminApp) "طلب جديد في المطعم" else "طلب توصيل جديد!",
                        body = if (newCount == 1) "وصل طلب جديد من تطبيق الزبون الآن" else "وصل $newCount طلبات جديدة الآن",
                        isMessage = false,
                        openStaffApp = openStaffApp,
                        openAdminApp = openAdminApp,
                        soundEnabled = settings.value.soundAlertsEnabled
                    )
                }
                if (notifyOnStageChange && stageUpdates.isNotEmpty()) {
                    val (orderNum, newStage) = stageUpdates.first()
                    val body = if (stageUpdates.size == 1) {
                        "طلب #$orderNum: ${newStage.labelAr}"
                    } else {
                        "تم تحديث حالة ${stageUpdates.size} طلبات الآن"
                    }
                    AlertNotifier.postNotification(
                        context = appCtx,
                        notificationId = notifSeq++,
                        title = "تحديث حالة طلبك",
                        body = body,
                        isMessage = false,
                        openStaffApp = false,
                        openAdminApp = false,
                        soundEnabled = settings.value.soundAlertsEnabled
                    )
                }
            }
            initialCloudSyncDone = true
        }
    }

    private var initialOrderMsgsDone = false
    private var initialTableMsgsDone = false

    fun syncOrderMessagesFromCloud(
        cloudMessages: List<CloudOrderMessage>,
        myUid: String?,
        openStaffApp: Boolean = false,
        openAdminApp: Boolean = false
    ) {
        viewModelScope.launch {
            val added = repo.upsertOrderMessagesFromCloud(cloudMessages)
            val remote = added.filter {
                it.senderUid != myUid &&
                    it.sender != "system" &&
                    !(it.channel == "dc" && !openStaffApp && !openAdminApp)
            }
            val now = System.currentTimeMillis()
            val shouldAlert = remote.filter { m ->
                initialOrderMsgsDone || ((now - (m.createdAt?.toDate()?.time ?: now)) in -10_000L..120_000L)
            }
            if (shouldAlert.isNotEmpty()) {
                val last = shouldAlert.last()
                val matchedOrder = orders.value.firstOrNull { it.id == last.orderId }
                val roleName = when (last.sender) {
                    "customer" -> "الزبون"
                    "cashier" -> "المحاسب"
                    "driver" -> "السائق"
                    else -> ""
                }
                val resolvedName = last.senderName.trim().ifBlank {
                    when (last.sender) {
                        "customer" -> matchedOrder?.customerName.orEmpty().trim()
                        "driver" -> matchedOrder?.driverName.orEmpty().trim()
                        else -> ""
                    }
                }
                val senderTitle = when {
                    resolvedName.isNotBlank() && roleName.isNotBlank() -> "رسالة من $resolvedName ($roleName)"
                    resolvedName.isNotBlank() -> "رسالة من $resolvedName"
                    roleName.isNotBlank() -> "رسالة من $roleName"
                    else -> "رسالة جديدة"
                }
                AlertNotifier.postNotification(
                    context = appCtx,
                    notificationId = notifSeq++,
                    title = senderTitle,
                    body = last.text.take(120),
                    isMessage = true,
                    openStaffApp = openStaffApp,
                    openAdminApp = openAdminApp,
                    soundEnabled = settings.value.soundAlertsEnabled
                )
                _toastMessage.emit("$senderTitle: ${last.text.take(60)}")
            }
            initialOrderMsgsDone = true
        }
    }

    fun syncTableMessagesFromCloud(
        cloudMessages: List<CloudTableMessage>,
        isStaffOrAdmin: Boolean,
        openStaffApp: Boolean = false,
        openAdminApp: Boolean = false
    ) {
        viewModelScope.launch {
            val idMap = _tableMsgDocIds.value.toMutableMap()
            cloudMessages.forEach { m ->
                if (m.id.isNotBlank()) idMap[stableCloudLongId(m.id)] = m.id
            }
            _tableMsgDocIds.value = idMap
            val (added, replied) = repo.upsertTableMessagesFromCloud(cloudMessages)
            if (initialTableMsgsDone) {
                if (isStaffOrAdmin && added.isNotEmpty()) {
                    val last = added.first()
                    val title = "رسالة جديدة من طاولة ${last.tableNumber}"
                    AlertNotifier.postNotification(
                        context = appCtx,
                        notificationId = notifSeq++,
                        title = title,
                        body = last.text.take(120),
                        isMessage = true,
                        openStaffApp = openStaffApp,
                        openAdminApp = openAdminApp,
                        soundEnabled = settings.value.soundAlertsEnabled
                    )
                    _toastMessage.emit("$title: ${last.text.take(60)}")
                } else if (!isStaffOrAdmin && replied.isNotEmpty()) {
                    val last = replied.first()
                    val replier = last.repliedBy.trim().ifBlank { "الكاشير" }
                    val title = "رد من $replier • طاولة ${last.tableNumber}"
                    AlertNotifier.postNotification(
                        context = appCtx,
                        notificationId = notifSeq++,
                        title = title,
                        body = last.reply.take(120),
                        isMessage = true,
                        openStaffApp = false,
                        openAdminApp = false,
                        soundEnabled = settings.value.soundAlertsEnabled
                    )
                    _toastMessage.emit("$title: ${last.reply.take(60)}")
                }
            }
            initialTableMsgsDone = true
        }
    }

    fun syncDriversFromCloud(cloudDrivers: List<CloudDriver>) {
        _cloudDrivers.value = cloudDrivers
        viewModelScope.launch {
            repo.syncDriversFromCloud(cloudDrivers)
        }
    }

    fun syncOffersFromCloud(offersJson: String, timeOffersJson: String) {
        viewModelScope.launch {
            repo.syncOffersFromCloud(offersJson, timeOffersJson)
        }
    }

    fun syncConfigFromCloud(cfg: CloudRestaurantConfig) {
        viewModelScope.launch {
            repo.syncConfigFromCloud(cfg)
        }
    }

    fun syncMenuItemsFromCloud(cloudItems: List<CloudMenuItem>) {
        viewModelScope.launch {
            repo.syncMenuItemsFromCloud(cloudItems)
        }
    }

    // Admin Menu CRUD + Categories + Offers + Bulk Pricing
    fun addMenuItem(
        name: String,
        price: Int,
        category: String,
        description: String,
        tagsCsv: String,
        isPopular: Boolean,
        imageUri: String = "",
        isAvailable: Boolean = true
    ) {
        viewModelScope.launch {
            repo.addMenuItem(
                MenuItemEntity(
                    name = name.trim(),
                    price = price.coerceAtLeast(0),
                    category = category.trim().ifBlank { "أخرى" },
                    description = description.trim(),
                    tagsCsv = tagsCsv.trim(),
                    isPopular = isPopular,
                    imageUri = imageUri,
                    isAvailable = isAvailable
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
            ImageStorage.deleteFileIfOwned(item.imageUri)
            repo.deleteMenuItem(item)
            _toastMessage.emit("تم حذف الصنف")
        }
    }

    fun renameCategory(oldName: String, newName: String) {
        viewModelScope.launch {
            repo.renameCategory(oldName, newName)
            _toastMessage.emit("تم تعديل اسم القسم")
        }
    }

    fun bulkAdjustPrices(percentDelta: Int) {
        viewModelScope.launch {
            repo.bulkAdjustPrices(percentDelta)
            val sign = if (percentDelta > 0) "+$percentDelta%" else "$percentDelta%"
            _toastMessage.emit("تم تعديل أسعار المنيو بنسبة $sign")
        }
    }

    fun saveOffers(newOffers: List<OfferItem>) {
        viewModelScope.launch {
            repo.updateSettings(settings.value.copy(offersJson = FormatAndJson.serializeOffers(newOffers)))
            _toastMessage.emit("تم حفظ العروض بنجاح")
        }
    }

    fun saveTimeOffers(newOffers: List<TimeOfferItem>) {
        viewModelScope.launch {
            repo.updateSettings(settings.value.copy(timeOffersJson = FormatAndJson.serializeTimeOffers(newOffers)))
            _toastMessage.emit("تم حفظ عروض الوقت بنجاح")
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

    // Staff Access Approval System
    fun submitStaffAccessRequest(name: String, role: String, phone: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repo.submitAccessRequest(name, role, phone)
            staffPrefs.edit().putLong("active_request_id", newId).apply()
            _activeStaffRequestId.value = newId
            _toastMessage.emit("تم إرسال طلب الإذن إلى الإدارة بنجاح")
        }
    }

    fun clearActiveStaffRequest() {
        staffPrefs.edit().remove("active_request_id").apply()
        _activeStaffRequestId.value = 0L
        _cashierLoggedIn.value = false
        _loggedInDriverName.value = null
    }

    fun approveStaffAccessRequest(request: StaffAccessRequestEntity, pin: String) {
        viewModelScope.launch {
            val finalPin = pin.trim().ifBlank { (1000 + SecureRandom().nextInt(9000)).toString() }
            repo.approveAccessRequest(request, finalPin)
            _toastMessage.emit("تم اعتماد دخول ${request.staffName}")
        }
    }

    fun updateStaffAccessStatus(request: StaffAccessRequestEntity, status: String) {
        viewModelScope.launch {
            repo.updateAccessStatus(request, status)
            val msg = when (status) {
                "rejected" -> "تم رفض الطلب"
                "revoked" -> "تم إيقاف صلاحية ${request.staffName} فوراً"
                "approved" -> "تمت إعادة تفعيل صلاحية ${request.staffName}"
                else -> "تم تحديث حالة الطلب"
            }
            _toastMessage.emit(msg)
        }
    }

    fun deleteStaffAccessRequest(request: StaffAccessRequestEntity) {
        viewModelScope.launch {
            repo.deleteAccessRequest(request)
            _toastMessage.emit("تم حذف سجل الموظف")
        }
    }

    fun activateApprovedSession(request: StaffAccessRequestEntity) {
        when (request.role) {
            "cashier", "kitchen" -> _cashierLoggedIn.value = true
            "driver" -> _loggedInDriverName.value = request.staffName
        }
    }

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
