package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.cloud.DEFAULT_WEB_MENU_URL
import com.example.data.local.AppSettingsEntity
import com.example.data.local.MenuItemEntity
import com.example.data.model.DreamCityCatalog
import com.example.data.model.OfferItem
import com.example.data.model.ThemeMode
import com.example.data.model.TimeOfferItem
import com.example.ui.components.CategoryCard
import com.example.ui.components.DishCard
import com.example.ui.components.DreamCityLogoBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.StatusDanger
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson
import kotlinx.coroutines.delay

private data class HeroOfferSlide(
    val id: String,
    val badge: String,
    val highlightPill: String,
    val title: String,
    val body: String,
    val drawableRes: Int,
    val isTimeOffer: Boolean,
    val targetCategoryHint: String? = null
)

private data class FlashMiniOffer(
    val id: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val drawableRes: Int,
    val targetCategoryHint: String? = null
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
    val isFiltering = searchQuery.isNotBlank() || selectedTag != "الكل"

    val displayedDishes = remember(isFiltering, filteredItems, popularItems, allMenuItems) {
        when {
            isFiltering -> filteredItems
            popularItems.isNotEmpty() -> popularItems
            else -> allMenuItems.filter { it.isAvailable }.take(12)
        }
    }

    val bannerTimeOffers = remember(activeTimeOffers, timeOffers) {
        activeTimeOffers.ifEmpty { timeOffers }
    }

    val heroSlides = remember(bannerTimeOffers, offers) {
        fun matchOfferDrawable(title: String, body: String, fallbackIdx: Int): Int {
            val txt = "$title $body".lowercase()
            return when {
                txt.contains("فطور") || txt.contains("صباح") || txt.contains("فول") || txt.contains("فاصوليا") || txt.contains("بيض") ->
                    R.drawable.img_dish_foul_yemeni
                txt.contains("عشاء") || txt.contains("غداء") || txt.contains("وليمة") || txt.contains("عائل") ->
                    R.drawable.img_yemeni_hero_feast
                txt.contains("مشاو") || txt.contains("كباب") || txt.contains("فحم") || txt.contains("شيش") || txt.contains("مظبي") || txt.contains("مضبي") ->
                    R.drawable.img_yemeni_grills
                txt.contains("مندي") || txt.contains("زربيان") || txt.contains("برياني") || txt.contains("رز") ->
                    R.drawable.img_yemeni_mandi
                txt.contains("حنيذ") || txt.contains("مدفون") || txt.contains("لحم") ->
                    R.drawable.img_dish_haneeth_lamb
                txt.contains("سمك") || txt.contains("بحر") || txt.contains("جمبري") ->
                    R.drawable.img_yemeni_seafood
                txt.contains("حلو") || txt.contains("كنافة") || txt.contains("بنت الصحن") || txt.contains("كيك") ->
                    R.drawable.img_yemeni_kunafa
                txt.contains("عصير") || txt.contains("مشروب") || txt.contains("كوكتيل") ->
                    R.drawable.img_dish_arayes_juice
                txt.contains("شاورما") || txt.contains("بيتزا") || txt.contains("برجر") || txt.contains("بروست") ->
                    R.drawable.img_yemeni_broast
                else -> {
                    val fallbacks = listOf(
                        R.drawable.img_yemeni_mandi,
                        R.drawable.img_yemeni_grills,
                        R.drawable.img_dish_haneeth_lamb,
                        R.drawable.img_yemeni_hero_feast
                    )
                    fallbacks[fallbackIdx % fallbacks.size]
                }
            }
        }
        val cloudSlides = buildList {
            bannerTimeOffers.forEachIndexed { idx, offer ->
                add(
                    HeroOfferSlide(
                        id = "time_$idx",
                        badge = "عرض وقتي نشط",
                        highlightPill = "لفترة محدودة",
                        title = offer.title,
                        body = offer.text,
                        drawableRes = matchOfferDrawable(offer.title, offer.text, idx),
                        isTimeOffer = true
                    )
                )
            }
            offers.forEachIndexed { idx, offer ->
                add(
                    HeroOfferSlide(
                        id = "offer_$idx",
                        badge = "عرض خاص",
                        highlightPill = "حصري الآن",
                        title = offer.title,
                        body = offer.text,
                        drawableRes = matchOfferDrawable(offer.title, offer.text, idx + 1),
                        isTimeOffer = false
                    )
                )
            }
        }
        val curatedSlides = listOf(
            HeroOfferSlide(
                id = "curated_feast",
                badge = "سفرة دريم سيتي",
                highlightPill = "تشكيلة العائلة",
                title = "وليمة يمنية أصيلة تجمع الأحباب",
                body = "مندي، حنيذ، ومدفون محضر طازجاً على نار هادئة مع الدقوس والسحاوق والسلطات.",
                drawableRes = R.drawable.img_yemeni_hero_feast,
                isTimeOffer = false,
                targetCategoryHint = "يمنية"
            ),
            HeroOfferSlide(
                id = "curated_mandi",
                badge = "الأكثر طلباً",
                highlightPill = "طازج يومياً",
                title = "مندي دريم سيتي بالبهارات الفاخرة",
                body = "أرز بسمتي نثري معطر بالزعفران والهيل يقدم ساخناً مع المرق والصوص الحار.",
                drawableRes = R.drawable.img_yemeni_mandi,
                isTimeOffer = true,
                targetCategoryHint = "أرز"
            ),
            HeroOfferSlide(
                id = "curated_grills",
                badge = "على الفحم",
                highlightPill = "نكهة الجمر",
                title = "مشاوي مشكلة ومظبي على الحجر",
                body = "أسياخ كباب وأوصال وشيش طاووق مشوية طازجاً عند الطلب مع الثوم والخبز الساخن.",
                drawableRes = R.drawable.img_yemeni_grills,
                isTimeOffer = false,
                targetCategoryHint = "مشوي"
            ),
            HeroOfferSlide(
                id = "curated_haneeth",
                badge = "طبق الشيف",
                highlightPill = "بالمرخ الأصيل",
                title = "حنيذ لحم بلدي يذوب في الفم",
                body = "متبل بالمرخ والتوابل اليمنية الأصيلة ومخبوز بعناية لنكهة تراثية لا تُنسى.",
                drawableRes = R.drawable.img_dish_haneeth_lamb,
                isTimeOffer = false,
                targetCategoryHint = "لحوم"
            ),
            HeroOfferSlide(
                id = "curated_kunafa",
                badge = "حلوى اليوم",
                highlightPill = "تحضير طازج",
                title = "كنافة ذهبية ومخبوزات شرقية ساخنة",
                body = "اختم وجبتك بكنافة مقرمشة أو بنت الصحن بالعسل والسمن البلدي الفاخر.",
                drawableRes = R.drawable.img_yemeni_kunafa,
                isTimeOffer = false,
                targetCategoryHint = "حلوي"
            ),
            HeroOfferSlide(
                id = "curated_juice",
                badge = "انتعاش طبيعي",
                highlightPill = "بارد ومنعش",
                title = "كوكتيل عرائسي وعصائر فواكه طازجة",
                body = "فواكه موسمية طبيعية محضرة لحظياً لإكمال سفرتك بألذ طعم منعش.",
                drawableRes = R.drawable.img_dish_arayes_juice,
                isTimeOffer = false,
                targetCategoryHint = "مشروب"
            )
        )
        (cloudSlides + curatedSlides).distinctBy { it.title }.take(8)
    }

    val flashOffers = remember {
        listOf(
            FlashMiniOffer(
                id = "flash_1",
                badge = "كومبو التوفير",
                title = "اختر وجبتك بميزانيتك",
                subtitle = "الكاشير الذكي يجمع لك الطبق والمشروب",
                tag = "اختار لي",
                drawableRes = R.drawable.img_dish_madhbi_stone,
                targetCategoryHint = "__SMART__"
            ),
            FlashMiniOffer(
                id = "flash_2",
                badge = "نكهة عدنية",
                title = "زربيان عدني بالزعفران",
                subtitle = "مع البطاطس والزبيب والدقوس الحار",
                tag = "الأكثر مبيعاً",
                drawableRes = R.drawable.img_dish_zurbian_adeni,
                targetCategoryHint = "أرز"
            ),
            FlashMiniOffer(
                id = "flash_3",
                badge = "مشاوي طازجة",
                title = "كباب وشيش على الجمر",
                subtitle = "يشوى فوراً عند تأكيد طلبك",
                tag = "ساخن",
                drawableRes = R.drawable.img_dish_kebab_skewers,
                targetCategoryHint = "مشوي"
            ),
            FlashMiniOffer(
                id = "flash_4",
                badge = "سهرة وحلا",
                title = "بنت الصحن بالسمن والعسل",
                subtitle = "رقائق مورقة طازجة من الفرن",
                tag = "فاخر",
                drawableRes = R.drawable.img_dish_bint_alsahn,
                targetCategoryHint = "فتة"
            ),
            FlashMiniOffer(
                id = "flash_5",
                badge = "وجبات سريعة",
                title = "شاورما وبيتزا طازجة",
                subtitle = "خيارات سريعة تناسب الجميع",
                tag = "جديد",
                drawableRes = R.drawable.img_dish_shawarma,
                targetCategoryHint = "شاورما"
            )
        )
    }

    val tickerText = remember(settings.restaurantName, settings.defaultDeliveryFee, bannerTimeOffers, offers) {
        val dynamicPart = buildList {
            bannerTimeOffers.forEach { add("⏰ ${it.title}: ${it.text}") }
            offers.forEach { add("🎁 ${it.title}: ${it.text}") }
        }.joinToString("   •   ")
        val basePart = listOf(
            "🔥 مشاوي ومندي دريم سيتي طازجة يومياً على الفحم",
            "🛵 توصيل سريع خلال 30–45 دقيقة (${FormatAndJson.formatPriceYr(settings.defaultDeliveryFee)})",
            "✨ جرب الكاشير الذكي لبناء وجبة حسب ميزانيتك ومزاجك",
            "🍯 لا تفوّت بنت الصحن والكنافة الساخنة والعصير العرائسي"
        ).joinToString("   •   ")
        if (dynamicPart.isNotBlank()) "$dynamicPart   •   $basePart" else basePart
    }

    val tagOptions = remember { listOf("الكل") + DreamCityCatalog.AVAILABLE_TAGS }

    fun openCategoryByHint(hint: String?) {
        if (hint == "__SMART__") {
            onOpenSmartPicker()
            return
        }
        val matched = if (!hint.isNullOrBlank()) {
            categoriesWithCount.firstOrNull { (cat, _) -> cat.contains(hint, ignoreCase = true) }?.first
        } else null
        if (matched != null) {
            onOpenCategory(matched)
        } else {
            onOpenSmartPicker()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        val dishColumns = if (maxWidth >= 600.dp) 3 else 2

        LazyColumn(
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Editorial Brand Header Bar
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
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
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Surface(
                                color = if (settings.deliveryEnabled) {
                                    BrandEmerald.copy(alpha = 0.14f)
                                } else {
                                    StatusDanger.copy(alpha = 0.14f)
                                },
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
                                            .background(if (settings.deliveryEnabled) BrandEmerald else StatusDanger)
                                    )
                                    Text(
                                        text = if (settings.deliveryEnabled) "مفتوح الآن • توصيل متاح" else "التوصيل متوقف مؤقتاً",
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
                            onClick = onCycleTheme,
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                val themeIcon = when (themeMode) {
                                    ThemeMode.NIGHT -> Icons.Rounded.DarkMode
                                    ThemeMode.DAY -> Icons.Rounded.LightMode
                                    ThemeMode.PARTY -> Icons.Rounded.Celebration
                                }
                                Icon(
                                    imageVector = themeIcon,
                                    contentDescription = "تبديل المظهر (${themeMode.labelAr})",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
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
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = "مراسلة المطعم",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Rounded Search Input + Horizontal Tag FilterChips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = "ابحث عن طبق أو قسم…",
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
                                tint = MaterialTheme.colorScheme.primary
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
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("menu_search_input")
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(tagOptions, key = { it }) { tag ->
                            val selected = selectedTag == tag
                            FilterChip(
                                selected = selected,
                                onClick = { onTagSelect(tag) },
                                label = {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outline
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_tag_chip_$tag")
                            )
                        }
                    }
                }
            }

            // 3. Animated Live Offers Marquee Ticker Bar
            if (!isFiltering) {
                item {
                    AnimatedOffersTicker(
                        text = tickerText,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // 4. Auto-Sliding Animated Hero Offers Carousel
            if (!isFiltering && heroSlides.isNotEmpty()) {
                item {
                    AnimatedHeroOffersCarousel(
                        slides = heroSlides,
                        onSlideClick = { slide -> openCategoryByHint(slide.targetCategoryHint) }
                    )
                }
            }

            // 5. Restaurant Highlights / Info Details Strip
            if (!isFiltering) {
                item {
                    RestaurantHighlightsStrip(
                        deliveryFeeText = FormatAndJson.formatPriceYr(settings.defaultDeliveryFee),
                        deliveryEnabled = settings.deliveryEnabled,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // 6. Animated Flash Mini-Offers Row ("عروض لا تفوتك")
            if (!isFiltering) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "عروض لا تفوتك",
                            actionText = "اختار لي",
                            onActionClick = onOpenSmartPicker,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(flashOffers, key = { it.id }) { offer ->
                                FlashMiniOfferCard(
                                    offer = offer,
                                    onClick = { openCategoryByHint(offer.targetCategoryHint) }
                                )
                            }
                        }
                    }
                }
            }

            // 7. Sleek "الكاشير الذكي" Banner Card
            if (!isFiltering) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF3E2208), Color(0xFF18110A))))
                            .clickable(onClick = onOpenSmartPicker)
                            .testTag("home_smart_picker_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "الكاشير الذكي — اختار لي",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFAF6F0),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "حدد مزاجك أو ميزانيتك ونبني لك وجبة متكاملة فوراً",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFF3D590).copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = "افتح الكاشير الذكي",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 8. Horizontal Categories Row using CategoryCard
            if (!isFiltering && categoriesWithCount.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            title = "الأقسام",
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(categoriesWithCount, key = { it.first }) { (catName, count) ->
                                CategoryCard(
                                    categoryName = catName,
                                    itemCount = count,
                                    onClick = { onOpenCategory(catName) },
                                    modifier = Modifier.width(156.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 9. Popular Dishes / Filtered Search Results Header
            item {
                SectionHeader(
                    title = if (isFiltering) "نتائج البحث (${displayedDishes.size})" else "الأكثر طلباً",
                    actionText = if (isFiltering) "مسح" else null,
                    onActionClick = if (isFiltering) {
                        {
                            onSearchChange("")
                            onTagSelect("الكل")
                        }
                    } else null,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // 10. Original 2-column (3-column on wide) DishCard Grid
            if (displayedDishes.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.SearchOff,
                        title = "لم نجد أطباقاً مطابقة",
                        subtitle = "جرّب البحث باسم طبق آخر أو اختر وسم «الكل»",
                        actionLabel = if (isFiltering) "عرض جميع الأطباق" else null,
                        onAction = if (isFiltering) {
                            {
                                onSearchChange("")
                                onTagSelect("الكل")
                            }
                        } else null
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
                            DishCard(
                                item = dish,
                                onClick = { onDishClick(dish) },
                                onAddClick = { onAddToCart(dish) },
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

@Composable
private fun AnimatedOffersTicker(
    text: String,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val infinite = rememberInfiniteTransition(label = "ticker_pulse")
    val dotAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dot_alpha"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, primary.copy(alpha = 0.42f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp)
        ) {
            Surface(
                color = primary.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = "شريط العروض المباشرة",
                        tint = primary,
                        modifier = Modifier
                            .size(14.dp)
                            .alpha(dotAlpha)
                    )
                    Text(
                        text = "عروض",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = primary
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .basicMarquee(
                        iterations = Int.MAX_VALUE,
                        velocity = 44.dp
                    )
            )
        }
    }
}

@Composable
private fun AnimatedHeroOffersCarousel(
    slides: List<HeroOfferSlide>,
    onSlideClick: (HeroOfferSlide) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val primary = MaterialTheme.colorScheme.primary

    LaunchedEffect(slides.size, pagerState.isScrollInProgress) {
        if (slides.size <= 1 || pagerState.isScrollInProgress) return@LaunchedEffect
        while (true) {
            delay(3800)
            if (!pagerState.isScrollInProgress) {
                val nextPage = (pagerState.currentPage + 1) % slides.size
                pagerState.animateScrollToPage(
                    page = nextPage,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "hero_fx")
    val kenBurnsScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.075f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ken_burns"
    )
    val shimmerShift by infinite.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(2900, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer_shift"
    )
    val badgePulse by infinite.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "badge_pulse"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hero_offers_pager")
        ) { page ->
            val slide = slides[page]
            val isCurrent = pagerState.currentPage == page
            Card(
                onClick = { onSlideClick(slide) },
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = primary.copy(alpha = if (isCurrent) 0.65f else 0.28f)
                ),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isCurrent) 4.dp else 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(208.dp)
                    .testTag("hero_offer_slide_${slide.id}")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = slide.drawableRes),
                        contentDescription = slide.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(if (isCurrent) kenBurnsScale else 1.0f)
                    )
                    // RTL-safe bottom-only scrim so the entire food photo stays bright and vivid
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.46f to Color.Transparent,
                                    0.72f to Color(0x880E0E11),
                                    1.0f to Color(0xE00E0E11)
                                )
                            )
                    )
                    // Subtle glossy sheen across active card without darkening the food photo
                    if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            primary.copy(alpha = 0.08f),
                                            Color.Transparent
                                        ),
                                        start = Offset(shimmerShift * 500f, 0f),
                                        end = Offset(shimmerShift * 500f + 200f, 340f)
                                    )
                                )
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = primary.copy(alpha = 0.94f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.alpha(badgePulse)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (slide.isTimeOffer) Icons.Rounded.Schedule else Icons.Rounded.LocalOffer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = slide.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            Surface(
                                color = Color(0xAA17171C),
                                border = BorderStroke(0.75.dp, primary.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = slide.highlightPill,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFF3D590),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = slide.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    shadow = Shadow(
                                        color = Color(0xCC000000),
                                        offset = Offset(0f, 2f),
                                        blurRadius = 6f
                                    )
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFAF6F0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = slide.body,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    shadow = Shadow(
                                        color = Color(0xCC000000),
                                        offset = Offset(0f, 1.5f),
                                        blurRadius = 5f
                                    )
                                ),
                                color = Color(0xFFF3EDE4),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "تصفح العرض الآن",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF3D590)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = null,
                                    tint = Color(0xFFF3D590),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated expanding dot indicators
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(slides.size) { index ->
                val selected = pagerState.currentPage == index
                val dotWidth by animateDpAsState(
                    targetValue = if (selected) 22.dp else 7.dp,
                    animationSpec = tween(280),
                    label = "dot_w"
                )
                val dotColor by animateColorAsState(
                    targetValue = if (selected) primary else MaterialTheme.colorScheme.outline,
                    animationSpec = tween(280),
                    label = "dot_c"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(7.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

@Composable
private fun RestaurantHighlightsStrip(
    deliveryFeeText: String,
    deliveryEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HighlightDetailCard(
            icon = Icons.Rounded.DeliveryDining,
            title = if (deliveryEnabled) "30–45 دقيقة" else "موقوف مؤقتاً",
            subtitle = "توصيل: $deliveryFeeText",
            tint = if (deliveryEnabled) BrandEmerald else StatusDanger,
            modifier = Modifier.weight(1f)
        )
        HighlightDetailCard(
            icon = Icons.Rounded.Star,
            title = "4.9 / 5.0",
            subtitle = "+1,200 تقييم",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        HighlightDetailCard(
            icon = Icons.Rounded.Verified,
            title = "طازج يومياً",
            subtitle = "تحضير عند الطلب",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HighlightDetailCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FlashMiniOfferCard(
    offer: FlashMiniOffer,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.75.dp, primary.copy(alpha = 0.4f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .width(246.dp)
            .height(104.dp)
            .testTag("flash_offer_card_${offer.id}")
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .fillMaxHeight()
            ) {
                Image(
                    painter = painterResource(id = offer.drawableRes),
                    contentDescription = offer.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = primary,
                    shape = RoundedCornerShape(bottomEnd = 10.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = offer.tag,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 11.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = offer.badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = primary,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = offer.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = offer.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
