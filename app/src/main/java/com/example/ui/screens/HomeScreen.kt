package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.model.DreamCityCatalog
import com.example.data.model.OfferItem
import com.example.data.model.ThemeMode
import com.example.data.model.TimeOfferItem
import com.example.ui.components.CategoryCard
import com.example.ui.components.DishCard
import com.example.ui.components.DishImage
import com.example.ui.components.DreamCityLogoBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryFoodDrawableRes
import com.example.ui.theme.StatusSuccess
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class HeroBannerData(
    val badge: String,
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val imageRes: Int,
    val icon: ImageVector,
    val onActionType: Int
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
    onAddToCart: (MenuItemEntity) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val isFiltering = searchQuery.isNotBlank() || selectedTag != "الكل"

    val heroBanners = remember(settings.restaurantName, settings.tagline, activeTimeOffers) {
        listOf(
            HeroBannerData(
                badge = "أصالة يمنية",
                title = settings.restaurantName,
                subtitle = settings.tagline.ifBlank { "مندي وسلتة وحنيذ يومياً طازج من التنور" },
                ctaLabel = "تصفح المنيو",
                imageRes = R.drawable.img_yemeni_hero_feast,
                icon = Icons.Rounded.RestaurantMenu,
                onActionType = 0
            ),
            HeroBannerData(
                badge = activeTimeOffers.firstOrNull()?.title ?: "عرض اليوم",
                title = activeTimeOffers.firstOrNull()?.text ?: "مندي لحم ودجاج على أصوله",
                subtitle = "نكهة الزعفران والهيل والفحم الطبيعي",
                ctaLabel = "اطلب الآن",
                imageRes = R.drawable.img_yemeni_mandi,
                icon = Icons.Rounded.LocalOffer,
                onActionType = 1
            ),
            HeroBannerData(
                badge = "توصيل سريع",
                title = "سلتة وفحسة ساخنة لباب بيتك",
                subtitle = "تابع طلبك لحظياً وتواصل مع السائق والمحاسب",
                ctaLabel = "اختر وجبتك",
                imageRes = R.drawable.img_yemeni_saltah,
                icon = Icons.Rounded.DeliveryDining,
                onActionType = 2
            )
        )
    }

    val signatureDish = remember(popularItems) {
        popularItems.firstOrNull {
            it.isAvailable && (
                it.name.contains("مندي") || it.name.contains("سلتة") ||
                    it.name.contains("سلته") || it.name.contains("فحسة") ||
                    it.name.contains("حنيذ") || it.name.contains("عريكة")
                )
        } ?: popularItems.firstOrNull { it.isAvailable }
    }

    val pagerState = rememberPagerState(pageCount = { heroBanners.size })
    LaunchedEffect(Unit) {
        while (true) {
            delay(4800)
            val next = (pagerState.currentPage + 1) % heroBanners.size
            pagerState.animateScrollToPage(next)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 3 else 2

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Modern Floating Brand Header
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            DreamCityLogoBadge(size = 46.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = settings.restaurantName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(StatusSuccess)
                                    )
                                    Text(
                                        text = if (settings.deliveryEnabled) "مفتوح الآن • توصيل متاح" else "مفتوح الآن",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            HeaderIconCircleButton(
                                icon = Icons.Rounded.Share,
                                contentDescription = "مشاركة رابط المنيو",
                                tint = MaterialTheme.colorScheme.primary,
                                tag = "share_menu_link_button",
                                onClick = {
                                    val waPart = if (settings.whatsappNumber.isNotBlank()) {
                                        "?wa=${settings.whatsappNumber.filter { it.isDigit() }}"
                                    } else ""
                                    val link = DEFAULT_WEB_MENU_URL + waPart
                                    ExternalIntents.shareText(
                                        context,
                                        "مشاركة رابط المنيو",
                                        "تصفح منيو ${settings.restaurantName} واطلب مباشرة من الرابط (بدون الحاجة لتثبيت التطبيق):\n$link"
                                    )
                                }
                            )
                            HeaderIconCircleButton(
                                icon = Icons.Rounded.Palette,
                                contentDescription = "تغيير الجو (${themeMode.labelAr})",
                                tint = MaterialTheme.colorScheme.primary,
                                tag = "theme_toggle_button",
                                onClick = onCycleTheme
                            )
                            HeaderIconCircleButton(
                                icon = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = "راسل الكاشير",
                                tint = MaterialTheme.colorScheme.onSurface,
                                tag = "table_chat_button",
                                onClick = onOpenTableChat
                            )
                        }
                    }
                }
            }

            // Sleek Search Input + Visual Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = "ابحث عن مندي، سلتة، عريكة، عصير…",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(30.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("menu_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val tags = listOf("الكل") + DreamCityCatalog.AVAILABLE_TAGS
                        items(tags) { tag ->
                            val selected = tag == selectedTag
                            FilterChip(
                                selected = selected,
                                onClick = { onTagSelect(tag) },
                                label = {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                ),
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("filter_chip_$tag")
                            )
                        }
                    }
                }
            }

            if (isFiltering) {
                item {
                    SectionHeader(title = "النتائج (${filteredItems.size})")
                }
                if (filteredItems.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.SearchOff,
                            title = "ما لقينا وجبة بهالمواصفات",
                            subtitle = "جرّب كلمة بحث ثانية أو اختر فلتر «الكل»",
                            actionLabel = "إعادة ضبط البحث",
                            onAction = {
                                onSearchChange("")
                                onTagSelect("الكل")
                            }
                        )
                    }
                } else {
                    val rows = filteredItems.chunked(columns)
                    items(rows) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                // Full-Bleed Real Food Photography Hero Carousel
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        HorizontalPager(
                            state = pagerState,
                            pageSpacing = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(206.dp)
                        ) { page ->
                            val banner = heroBanners[page]
                            Card(
                                shape = RoundedCornerShape(26.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable {
                                        when (banner.onActionType) {
                                            0 -> scope.launch { listState.animateScrollToItem(8) }
                                            1 -> onOpenCategory("أرز")
                                            else -> onOpenCategory("لحوم ودجاج ومشويات")
                                        }
                                    }
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Image(
                                        painter = painterResource(id = banner.imageRes),
                                        contentDescription = banner.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    // Editorial directional scrim for crisp white Arabic typography
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color.Black.copy(alpha = 0.16f),
                                                        Color.Black.copy(alpha = 0.52f),
                                                        Color.Black.copy(alpha = 0.88f)
                                                    )
                                                )
                                            )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.45f)
                                                    )
                                                )
                                            )
                                    )

                                    Column(
                                        verticalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(18.dp)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = banner.icon,
                                                    contentDescription = null,
                                                    tint = Color(0xFF17110A),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = banner.badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFF17110A)
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.fillMaxWidth(0.9f)) {
                                            Text(
                                                text = banner.title,
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFFFFFAF0),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                lineHeight = 25.sp
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = banner.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFFFDF9B),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Surface(
                                                color = Color.White.copy(alpha = 0.94f),
                                                shape = RoundedCornerShape(20.dp)
                                            ) {
                                                Text(
                                                    text = banner.ctaLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFF17110A),
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(heroBanners.size) { index ->
                                val active = pagerState.currentPage == index
                                val dotWidth by animateDpAsState(
                                    targetValue = if (active) 24.dp else 7.dp,
                                    label = "hero_dot_width"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(dotWidth)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        )
                                )
                            }
                        }
                    }
                }

                // Story-Style Quick Category Photo Bubbles
                if (categoriesWithCount.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(categoriesWithCount, key = { it.first }) { (catName, _) ->
                                CategoryStoryBubble(
                                    categoryName = catName,
                                    onClick = { onOpenCategory(catName) }
                                )
                            }
                        }
                    }
                }

                // Compact Quick Action Pills
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactActionPill(
                            title = "الأكثر طلباً",
                            icon = Icons.Rounded.LocalFireDepartment,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = { scope.launch { listState.animateScrollToItem(6) } },
                            modifier = Modifier.weight(1f)
                        )
                        CompactActionPill(
                            title = "اختار لي",
                            icon = Icons.Rounded.AutoAwesome,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = onOpenSmartPicker,
                            modifier = Modifier.weight(1f)
                        )
                        CompactActionPill(
                            title = "الأقسام",
                            icon = Icons.Rounded.GridView,
                            accent = MaterialTheme.colorScheme.tertiary,
                            onClick = { scope.launch { listState.animateScrollToItem(8) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Offers Strip (shows ALL time offers + ALL permanent offers)
                val allTimeOffers = if (timeOffers.isNotEmpty()) timeOffers else activeTimeOffers
                if (allTimeOffers.isNotEmpty() || offers.isNotEmpty()) {
                    item {
                        SectionHeader(title = "العروض المتوفرة (${offers.size + allTimeOffers.size})")
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(offers) { o ->
                                OfferEditorialCard(
                                    title = o.title,
                                    text = o.text,
                                    isTimeOffer = false,
                                    badgeLabel = "عرض مميز",
                                    isActive = true,
                                    onClick = { onOpenCategory("أكلات يمنية أصيلة") }
                                )
                            }
                            items(allTimeOffers) { o ->
                                val isActiveNow = activeTimeOffers.any {
                                    it.title == o.title && it.fromHour == o.fromHour && it.toHour == o.toHour
                                }
                                OfferEditorialCard(
                                    title = o.title,
                                    text = o.text,
                                    isTimeOffer = true,
                                    badgeLabel = if (isActiveNow) "متاح الآن" else "${o.fromHour}:00 - ${o.toHour}:00",
                                    isActive = isActiveNow,
                                    onClick = { onOpenCategory("أكلات يمنية أصيلة") }
                                )
                            }
                        }
                    }
                }

                // Signature Yemeni Spotlight Dish
                if (signatureDish != null) {
                    item {
                        SignatureDishSpotlightCard(
                            dish = signatureDish,
                            onClick = { onDishClick(signatureDish) },
                            onAddClick = { onAddToCart(signatureDish) }
                        )
                    }
                }

                // Popular Dishes Horizontal Rail
                if (popularItems.isNotEmpty()) {
                    item {
                        SectionHeader(title = "الأكثر طلباً")
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(popularItems, key = { it.id }) { dish ->
                                DishCard(
                                    item = dish,
                                    onClick = { onDishClick(dish) },
                                    onAddClick = { onAddToCart(dish) },
                                    modifier = Modifier.width(178.dp)
                                )
                            }
                        }
                    }
                }

                // Full Menu Categories Grid
                item {
                    SectionHeader(title = "استكشف الأقسام (${categoriesWithCount.size})")
                }
                val catRows = categoriesWithCount.chunked(columns)
                items(catRows) { rowCats ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowCats.forEach { (catName, count) ->
                            CategoryCard(
                                categoryName = catName,
                                itemCount = count,
                                onClick = { onOpenCategory(catName) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - rowCats.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Refined Footer
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp)
                        ) {
                            Text(
                                text = "شكراً لاختياركم ${settings.restaurantName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "المظهر: ${themeMode.labelAr} • ${FormatAndJson.formatArabicDate()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderIconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun CategoryStoryBubble(
    categoryName: String,
    onClick: () -> Unit
) {
    val imgRes = remember(categoryName) { categoryFoodDrawableRes(categoryName) }
    val shortLabel = remember(categoryName) {
        categoryName
            .replace("أكلات يمنية أصيلة", "أكلات يمنية")
            .replace("لحوم ودجاج ومشويات", "مشويات ولحوم")
            .replace("أطباق عربية وشوربات", "إدامات وشوربة")
            .replace("بيتزا وبرجر وسندوتشات", "بيتزا وبرجر")
            .replace("حلويات ومثلجات", "حلويات")
            .replace("شاورما وبروست", "بروست وشاورما")
            .replace("فتة ومخبوزات", "فتة وملوح")
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(74.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary
                        )
                    ),
                    shape = CircleShape
                )
                .padding(3.dp)
                .clip(CircleShape)
        ) {
            Image(
                painter = painterResource(id = imgRes),
                contentDescription = categoryName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = shortLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CompactActionPill(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier.heightIn(min = 50.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SignatureDishSpotlightCard(
    dish: MenuItemEntity,
    onClick: () -> Unit,
    onAddClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                DishImage(
                    imagePath = dish.imageUri,
                    category = dish.category,
                    contentDescription = dish.name,
                    dishName = dish.name,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color(0xFF17110A),
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "مختار",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF17110A),
                            fontSize = 10.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "طبق اليوم المميز",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = dish.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dish.description.ifBlank { "محضّر طازجاً على الطريقة اليمنية الأصيلة" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = FormatAndJson.formatPriceYr(dish.price),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("أضف", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun OfferEditorialCard(
    title: String,
    text: String,
    isTimeOffer: Boolean,
    badgeLabel: String = "",
    isActive: Boolean = true,
    onClick: () -> Unit = {}
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        ),
        modifier = Modifier.width(274.dp)
    ) {
        Row(
            modifier = Modifier
                .background(
                    if (isActive) Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    ) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isTimeOffer) MaterialTheme.colorScheme.secondary.copy(alpha = if (isActive) 0.16f else 0.08f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isTimeOffer) Icons.Rounded.Schedule else Icons.Rounded.LocalOffer,
                    contentDescription = null,
                    tint = if (isTimeOffer && isActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (badgeLabel.isNotBlank()) {
                        Surface(
                            color = if (isTimeOffer && isActive) MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                            else if (isActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isTimeOffer && isActive) MaterialTheme.colorScheme.secondary
                                else if (isActive) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
