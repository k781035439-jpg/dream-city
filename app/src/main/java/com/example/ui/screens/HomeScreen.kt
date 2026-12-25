package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Share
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
import com.example.ui.components.DreamCityLogoBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryFoodDrawableRes
import com.example.ui.theme.StatusSuccess
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson
import kotlinx.coroutines.delay

private data class HomeHeroSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val imageRes: Int,
    val targetCategory: String?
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
    val context = LocalContext.current
    val isFiltering = searchQuery.isNotBlank() || selectedTag != "الكل"

    val heroSlides = remember(settings.restaurantName, settings.tagline, activeTimeOffers) {
        listOf(
            HomeHeroSlide(
                badge = "مطبخ يمني أصيل",
                title = settings.restaurantName,
                subtitle = settings.tagline.ifBlank { "مندي وسلتة وحنيذ طازج يومياً من التنور" },
                ctaLabel = "تصفح الأكلات اليمنية",
                imageRes = R.drawable.img_yemeni_hero_feast,
                targetCategory = "أكلات يمنية أصيلة"
            ),
            HomeHeroSlide(
                badge = activeTimeOffers.firstOrNull()?.title ?: "عرض اليوم",
                title = activeTimeOffers.firstOrNull()?.text ?: "مندي لحم ودجاج على أصوله",
                subtitle = "نكهة الزعفران والهيل والفحم الطبيعي",
                ctaLabel = "اكتشف قسم الأرز",
                imageRes = R.drawable.img_yemeni_mandi,
                targetCategory = "أرز"
            ),
            HomeHeroSlide(
                badge = "مشويات طازجة",
                title = "تشكيلة مشاوي على الفحم",
                subtitle = "كباب وأوصال وشيش طاووق محضرة يومياً",
                ctaLabel = "اطلب الآن",
                imageRes = R.drawable.img_yemeni_grills,
                targetCategory = "لحوم ودجاج ومشويات"
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { heroSlides.size })
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000)
            val next = (pagerState.currentPage + 1) % heroSlides.size
            pagerState.animateScrollToPage(next)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 3 else 2

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Clean Frameless Top Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        DreamCityLogoBadge(size = 42.dp)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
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
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        MinimalHeaderIcon(
                            icon = Icons.Rounded.Share,
                            contentDescription = "مشاركة رابط المنيو",
                            tint = MaterialTheme.colorScheme.onSurface,
                            tag = "share_menu_link_button",
                            onClick = {
                                val waPart = if (settings.whatsappNumber.isNotBlank()) {
                                    "?wa=${settings.whatsappNumber.filter { it.isDigit() }}"
                                } else ""
                                val link = DEFAULT_WEB_MENU_URL + waPart
                                ExternalIntents.shareText(
                                    context,
                                    "مشاركة رابط المنيو",
                                    "تصفح منيو ${settings.restaurantName} واطلب مباشرة من الرابط:\n$link"
                                )
                            }
                        )
                        MinimalHeaderIcon(
                            icon = Icons.Rounded.Palette,
                            contentDescription = "تغيير المظهر (${themeMode.labelAr})",
                            tint = MaterialTheme.colorScheme.primary,
                            tag = "theme_toggle_button",
                            onClick = onCycleTheme
                        )
                        MinimalHeaderIcon(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = "راسل المطعم",
                            tint = MaterialTheme.colorScheme.onSurface,
                            tag = "table_chat_button",
                            onClick = onOpenTableChat
                        )
                    }
                }
            }

            // 2. Clean Search Field + Compact Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = "ابحث عن مندي، سلتة، مشويات، عصير…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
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
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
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
                                    borderColor = MaterialTheme.colorScheme.outline
                                ),
                                shape = RoundedCornerShape(12.dp),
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
                    SectionHeader(title = "نتائج البحث (${filteredItems.size})")
                }
                if (filteredItems.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.SearchOff,
                            title = "لم نجد وجبة مطابقة",
                            subtitle = "جرّب كلمة أخرى أو اختر «الكل»",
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
                // 3. Refined Editorial Hero Banner
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        HorizontalPager(
                            state = pagerState,
                            pageSpacing = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(184.dp)
                        ) { page ->
                            val slide = heroSlides[page]
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable {
                                        val cat = slide.targetCategory
                                        if (cat != null && categoriesWithCount.any { it.first == cat }) {
                                            onOpenCategory(cat)
                                        }
                                    }
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Image(
                                        painter = painterResource(id = slide.imageRes),
                                        contentDescription = slide.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.horizontalGradient(
                                                    0.0f to Color.Transparent,
                                                    0.38f to Color(0x400E0E11),
                                                    0.72f to Color(0xBB0E0E11),
                                                    1.0f to Color(0xEB0E0E11)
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
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = slide.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.fillMaxWidth(0.86f)) {
                                            Text(
                                                text = slide.title,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = slide.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.85f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Surface(
                                                color = Color.White,
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text(
                                                    text = slide.ctaLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFF141416),
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            repeat(heroSlides.size) { index ->
                                val active = pagerState.currentPage == index
                                val dotWidth by animateDpAsState(
                                    targetValue = if (active) 20.dp else 6.dp,
                                    label = "hero_dot"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(5.dp)
                                        .width(dotWidth)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                        )
                                )
                            }
                        }
                    }
                }

                // 4. Clean Quick Category Strip (Rounded Square Thumbnails)
                if (categoriesWithCount.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(categoriesWithCount, key = { "quick_${it.first}" }) { (catName, _) ->
                                QuickCategoryChip(
                                    categoryName = catName,
                                    onClick = { onOpenCategory(catName) }
                                )
                            }
                        }
                    }
                }

                // 5. Tidy Offers Strip
                val allTimeOffers = if (timeOffers.isNotEmpty()) timeOffers else activeTimeOffers
                if (offers.isNotEmpty() || allTimeOffers.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(title = "العروض المتاحة")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(offers) { o ->
                                    CleanOfferCard(
                                        title = o.title,
                                        text = o.text,
                                        badgeLabel = "عرض مميز",
                                        isActive = true,
                                        onClick = { onOpenCategory("أكلات يمنية أصيلة") }
                                    )
                                }
                                items(allTimeOffers) { o ->
                                    val isActiveNow = activeTimeOffers.any {
                                        it.title == o.title && it.fromHour == o.fromHour && it.toHour == o.toHour
                                    }
                                    CleanOfferCard(
                                        title = o.title,
                                        text = o.text,
                                        badgeLabel = if (isActiveNow) "متاح الآن" else "${o.fromHour}:00 - ${o.toHour}:00",
                                        isActive = isActiveNow,
                                        onClick = { onOpenCategory("أكلات يمنية أصيلة") }
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Popular Dishes Rail (Unobstructed Food Photography Cards)
                if (popularItems.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(title = "الأكثر طلباً")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(popularItems, key = { "pop_${it.id}" }) { dish ->
                                    DishCard(
                                        item = dish,
                                        onClick = { onDishClick(dish) },
                                        onAddClick = { onAddToCart(dish) },
                                        modifier = Modifier.width(172.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 7. Organized 2-Column Menu Categories Grid
                item {
                    SectionHeader(title = "أقسام المنيو (${categoriesWithCount.size})")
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

                // 8. Sleek Smart Picker Callout
                item {
                    Surface(
                        onClick = onOpenSmartPicker,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "محتار وش تطلب؟",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "دعنا نختار لك وجبة متكاملة حسب ذوقك وميزانيتك",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                Icons.Rounded.ChevronLeft,
                                contentDescription = "فتح اختار لي",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 9. Minimal Footer
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = "شكراً لاختياركم ${settings.restaurantName}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${themeMode.labelAr} • ${FormatAndJson.formatArabicDate()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalHeaderIcon(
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
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun QuickCategoryChip(
    categoryName: String,
    onClick: () -> Unit
) {
    val imgRes = remember(categoryName) { categoryFoodDrawableRes(categoryName) }
    val shortLabel = remember(categoryName) {
        categoryName
            .replace("أكلات يمنية أصيلة", "يمنية")
            .replace("لحوم ودجاج ومشويات", "مشويات")
            .replace("أطباق عربية وشوربات", "شوربات")
            .replace("بيتزا وبرجر وسندوتشات", "بيتزا وبرجر")
            .replace("حلويات ومثلجات", "حلويات")
            .replace("شاورما وبروست", "بروست")
            .replace("فتة ومخبوزات", "فتة وملوح")
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
        ) {
            Image(
                painter = painterResource(id = imgRes),
                contentDescription = categoryName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = shortLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CleanOfferCard(
    title: String,
    text: String,
    badgeLabel: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val thumbRes = remember(title) {
        when {
            title.contains("فطور") -> R.drawable.img_dish_foul_yemeni
            title.contains("وليمة") -> R.drawable.img_dish_lamb_feast
            title.contains("غداء") || title.contains("مندي") -> R.drawable.img_yemeni_mandi
            title.contains("مشكل") || title.contains("زربيان") -> R.drawable.img_dish_zurbian_adeni
            title.contains("مظبي") -> R.drawable.img_dish_madhbi_stone
            title.contains("مشويات") || title.contains("سهرة") -> R.drawable.img_dish_shawaya_rotisserie
            title.contains("حلى") || title.contains("عصرية") || title.contains("قهوة") -> R.drawable.img_dish_maasoub_areekah
            title.contains("سريع") || title.contains("الليل") -> R.drawable.img_yemeni_broast
            else -> R.drawable.img_yemeni_hero_feast
        }
    }
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 0.75.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .width(276.dp)
            .height(86.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            Image(
                painter = painterResource(id = thumbRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (isActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
