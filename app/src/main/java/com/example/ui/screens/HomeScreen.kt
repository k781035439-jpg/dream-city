package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.cloud.DEFAULT_WEB_MENU_URL
import com.example.data.local.AppSettingsEntity
import com.example.data.local.MenuItemEntity
import com.example.data.model.OfferItem
import com.example.data.model.ThemeMode
import com.example.data.model.TimeOfferItem
import com.example.ui.components.DreamCityLogoBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HorizontalDishCard
import com.example.ui.components.categoryFoodDrawableRes
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldLight
import com.example.ui.theme.BrandEmeraldSoft
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeDark
import com.example.ui.theme.BrandOrangeSoft
import com.example.ui.theme.StatusDanger
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson
import kotlinx.coroutines.delay

private data class HeroPromoSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val imageRes: Int,
    val ctaLabel: String = "اطلب الآن"
)

@Composable
fun HomeScreen(
    settings: AppSettingsEntity,
    themeMode: ThemeMode,
    offers: List<OfferItem>,
    timeOffers: List<TimeOfferItem> = emptyList(),
    activeTimeOffers: List<TimeOfferItem>,
    popularItems: List<MenuItemEntity>,
    categoriesWithCount: List<Pair<String, Int>>,
    searchQuery: String,
    selectedTag: String,
    filteredItems: List<MenuItemEntity>,
    onSearchChange: (String) -> Unit,
    onTagSelect: (String) -> Unit,
    onCycleTheme: () -> Unit,
    onOpenTableChat: () -> Unit,
    onOpenSmartPicker: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onDishClick: (MenuItemEntity) -> Unit,
    onAddToCart: (MenuItemEntity) -> Unit,
    allMenuItems: List<MenuItemEntity> = emptyList(),
    cartCount: Int = 0,
    cartSubtotal: Int = 0,
    cartQuantities: Map<Int, Int> = emptyMap(),
    onUpdateCartQty: ((Int, Int) -> Unit)? = null,
    onOpenCart: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf("الكل") }

    val sourceItems = remember(allMenuItems, popularItems, filteredItems) {
        when {
            allMenuItems.isNotEmpty() -> allMenuItems
            filteredItems.isNotEmpty() -> filteredItems
            else -> popularItems
        }
    }

    val isSearching = searchQuery.isNotBlank() || selectedTag != "الكل"

    val displayedDishes = remember(isSearching, filteredItems, selectedCategory, sourceItems, popularItems) {
        when {
            isSearching -> filteredItems
            selectedCategory == "الكل" -> {
                val top = popularItems.ifEmpty { sourceItems.filter { it.isAvailable }.take(14) }
                val rest = sourceItems.filter { candidate -> top.none { it.id == candidate.id } }
                (top + rest).take(30)
            }
            else -> sourceItems.filter { it.category == selectedCategory }
        }
    }

    val heroSlides = remember(offers, activeTimeOffers, timeOffers) {
        val fromCloud = (activeTimeOffers.ifEmpty { timeOffers }.map {
            HeroPromoSlide(
                badge = "عرض لفترة محدودة",
                title = it.title,
                subtitle = it.text,
                imageRes = R.drawable.img_yemeni_grills
            )
        } + offers.mapIndexed { idx, o ->
            HeroPromoSlide(
                badge = "عرض خاص",
                title = o.title,
                subtitle = o.text,
                imageRes = if (idx % 2 == 0) R.drawable.img_yemeni_hero_feast else R.drawable.img_yemeni_mandi
            )
        })
        if (fromCloud.isNotEmpty()) {
            fromCloud.take(5)
        } else {
            listOf(
                HeroPromoSlide(
                    badge = "الأكثر مبيعاً",
                    title = "ولائم دريم سيتي الفاخرة",
                    subtitle = "مندي وحنيذ ومشويات طازجة تُحضّر على الفحم يومياً",
                    imageRes = R.drawable.img_yemeni_hero_feast
                ),
                HeroPromoSlide(
                    badge = "توصيل سريع",
                    title = "مشويات ساخنة لباب بيتك",
                    subtitle = "اطلب الآن وتابع طلبك خطوة بخطوة حتى الوصول",
                    imageRes = R.drawable.img_yemeni_grills
                ),
                HeroPromoSlide(
                    badge = "حلويات طازجة",
                    title = "كنافة وبنت الصحن بالعسل",
                    subtitle = "أكمل سفرتك بأشهى الحلويات الشرقية والعصائر الطبيعية",
                    imageRes = R.drawable.img_yemeni_kunafa
                )
            )
        }
    }

    val pagerState = rememberPagerState(pageCount = { heroSlides.size })
    LaunchedEffect(heroSlides.size) {
        if (heroSlides.size > 1) {
            while (true) {
                delay(4500)
                val next = (pagerState.currentPage + 1) % heroSlides.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    // Gentle scale pulse on floating cart bar when items are added
    var cartPulse by remember { mutableStateOf(false) }
    LaunchedEffect(cartCount) {
        if (cartCount > 0) {
            cartPulse = true
            delay(280)
            cartPulse = false
        }
    }
    val cartBarScale by animateFloatAsState(
        targetValue = if (cartPulse) 1.03f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "floating_cart_pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Crisp Pure White Top Brand Header + Rounded Search Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            DreamCityLogoBadge(size = 44.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = settings.restaurantName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                // Live Open Emerald Status Pill
                                Surface(
                                    color = if (settings.deliveryEnabled) BrandEmeraldSoft else Color(0xFFFEE2E2),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (settings.deliveryEnabled) BrandEmeraldLight else StatusDanger)
                                        )
                                        Text(
                                            text = if (settings.deliveryEnabled) "مفتوح • توصيل 35 د" else "التوصيل متوقف مؤقتاً",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = if (settings.deliveryEnabled) BrandEmerald else StatusDanger,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val waPart = if (settings.whatsappNumber.isNotBlank()) {
                                        "?wa=${settings.whatsappNumber.filter { it.isDigit() }}"
                                    } else ""
                                    val link = DEFAULT_WEB_MENU_URL + waPart
                                    ExternalIntents.shareText(
                                        context,
                                        "مشاركة رابط المنيو",
                                        "تصفح منيو ${settings.restaurantName} واطلب مباشرة:\n$link"
                                    )
                                },
                                modifier = Modifier.testTag("share_menu_link_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "مشاركة المنيو",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onOpenTableChat,
                                modifier = Modifier.testTag("table_chat_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(BrandEmeraldSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = "مراسلة المطعم",
                                        tint = BrandEmerald,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Sleek Pill Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = "ابحث عن وجبة أو قسم…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = BrandEmerald
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "مسح البحث",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandEmerald,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            cursorColor = BrandEmerald
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("menu_search_input")
                    )
                }
            }

            // Main Scrollable Feed
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val isWide = maxWidth >= 600.dp
                val dishColumns = if (isWide) 2 else 1

                LazyColumn(
                    contentPadding = PaddingValues(
                        top = 14.dp,
                        bottom = if (cartCount > 0) 92.dp else 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (!isSearching) {
                        // 1. Rotating Hero Promo Banner Carousel
                        item {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HorizontalPager(
                                    state = pagerState,
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    pageSpacing = 12.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) { page ->
                                    val slide = heroSlides[page]
                                    HeroPromoBannerCard(
                                        slide = slide,
                                        onClick = {
                                            if (slide.badge.contains("حلويات")) {
                                                onOpenCategory("حلويات ومثلجات")
                                            } else {
                                                onOpenSmartPicker()
                                            }
                                        }
                                    )
                                }
                                if (heroSlides.size > 1) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        repeat(heroSlides.size) { index ->
                                            val active = pagerState.currentPage == index
                                            val width by animateDpAsState(
                                                targetValue = if (active) 22.dp else 7.dp,
                                                label = "banner_dot_w"
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .height(7.dp)
                                                    .width(width)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(
                                                        if (active) BrandOrange
                                                        else MaterialTheme.colorScheme.outlineVariant
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 2. Horizontal Circular Food Categories Strip
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "الأقسام",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "${categoriesWithCount.size} قسماً",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandEmerald
                                    )
                                }

                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    item(key = "cat_all") {
                                        CircularCategoryItem(
                                            label = "الكل",
                                            imageRes = R.drawable.img_yemeni_hero_feast,
                                            selected = selectedCategory == "الكل",
                                            onClick = { selectedCategory = "الكل" }
                                        )
                                    }
                                    items(categoriesWithCount, key = { it.first }) { (catName, _) ->
                                        CircularCategoryItem(
                                            label = shortCategoryLabel(catName),
                                            imageRes = categoryFoodDrawableRes(catName),
                                            selected = selectedCategory == catName,
                                            onClick = {
                                                selectedCategory = if (selectedCategory == catName) "الكل" else catName
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // 3. Slim Smart Picker Promo Card (keeps Smart Picker discoverable outside 4-tab bar!)
                        item {
                            Surface(
                                onClick = onOpenSmartPicker,
                                color = BrandEmeraldSoft,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("home_smart_picker_banner")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(BrandEmerald),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "محتار وش تطلب؟",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Black,
                                                color = BrandEmerald
                                            )
                                            Text(
                                                text = "دعنا نقترح لك وجبة متكاملة حسب مزاجك وميزانيتك",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(BrandOrange),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronLeft,
                                            contentDescription = "افتح اختار لي",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Section Title for Meals List
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    isSearching -> "نتائج البحث (${displayedDishes.size})"
                                    selectedCategory == "الكل" -> "الأكثر طلباً"
                                    else -> selectedCategory
                                },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (!isSearching && selectedCategory != "الكل") {
                                Surface(
                                    onClick = { onOpenCategory(selectedCategory) },
                                    color = BrandOrangeSoft,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.heightIn(min = 36.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "عرض القسم كاملاً",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandOrangeDark
                                        )
                                    }
                                }
                            } else if (isSearching) {
                                Surface(
                                    onClick = {
                                        onSearchChange("")
                                        onTagSelect("الكل")
                                    },
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.heightIn(min = 36.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "مسح البحث",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Meals List (Horizontal Cards — 1 col phone, 2 cols tablet)
                    if (displayedDishes.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.SearchOff,
                                title = "لم نجد وجبات مطابقة",
                                subtitle = "جرّب البحث باسم وجبة أخرى مثل مندي أو مشاوي أو كنافة",
                                actionLabel = if (isSearching) "إظهار جميع الوجبات" else null,
                                onAction = if (isSearching) {
                                    {
                                        onSearchChange("")
                                        onTagSelect("الكل")
                                        selectedCategory = "الكل"
                                    }
                                } else null
                            )
                        }
                    } else if (dishColumns == 1) {
                        items(displayedDishes, key = { it.id }) { dish ->
                            val qty = cartQuantities[dish.id] ?: 0
                            HorizontalDishCard(
                                item = dish,
                                qtyInCart = qty,
                                onClick = { onDishClick(dish) },
                                onAddClick = { onAddToCart(dish) },
                                onUpdateQty = onUpdateCartQty?.let { cb -> { delta -> cb(dish.id, delta) } },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        val rows = displayedDishes.chunked(dishColumns)
                        items(rows) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { dish ->
                                    val qty = cartQuantities[dish.id] ?: 0
                                    HorizontalDishCard(
                                        item = dish,
                                        qtyInCart = qty,
                                        onClick = { onDishClick(dish) },
                                        onAddClick = { onAddToCart(dish) },
                                        onUpdateQty = onUpdateCartQty?.let { cb -> { delta -> cb(dish.id, delta) } },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(dishColumns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tactile Floating Emerald Cart Summary Pill when Cart is Non-Empty
        AnimatedVisibility(
            visible = cartCount > 0,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                onClick = onOpenCart,
                color = BrandEmerald,
                shape = RoundedCornerShape(50),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(cartBarScale)
                    .heightIn(min = 54.dp)
                    .testTag("home_floating_cart_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(BrandOrange),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$cartCount",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "عرض السلة وإتمام الطلب",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Text(
                        text = FormatAndJson.formatPriceYr(cartSubtotal),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroPromoBannerCard(
    slide: HeroPromoSlide,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp)
            .testTag("hero_promo_banner")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = slide.imageRes),
                contentDescription = slide.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Rich directional emerald-dark scrim for crisp Arabic headline contrast
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xEB043225),
                            0.60f to Color(0xBA043225),
                            1.0f to Color(0x28000000)
                        )
                    )
            )
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Surface(
                    color = BrandOrange,
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = slide.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
                Column(modifier = Modifier.fillMaxWidth(0.76f)) {
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = slide.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CircularCategoryItem(
    label: String,
    imageRes: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("home_category_chip_$label")
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .shadow(if (selected) 5.dp else 2.dp, CircleShape, spotColor = if (selected) BrandEmerald else Color.Black.copy(alpha = 0.14f))
                .clip(CircleShape)
                .background(Color.White)
                .border(
                    width = if (selected) 2.5.dp else 1.5.dp,
                    color = if (selected) BrandEmerald else Color.White,
                    shape = CircleShape
                )
                .padding(if (selected) 3.dp else 0.dp)
        ) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
            color = if (selected) BrandEmerald else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private fun shortCategoryLabel(fullName: String): String = when {
    fullName.contains("يمنية") -> "يمنية"
    fullName.contains("مشويات") || fullName.contains("لحوم") -> "مشويات"
    fullName.contains("شاورما") || fullName.contains("بروست") -> "شاورما"
    fullName.contains("حلويات") -> "حلويات"
    fullName.contains("بيتزا") -> "بيتزا وبرجر"
    fullName.contains("فطور") -> "فطور"
    fullName.contains("فتة") -> "فتة ومخبوز"
    fullName.contains("شورب") || fullName.contains("عربية") -> "إدامات"
    else -> fullName
}
