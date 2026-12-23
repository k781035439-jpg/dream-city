package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Share
import com.example.util.ExternalIntents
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.util.FormatAndJson
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class HeroBannerData(
    val badge: String,
    val title: String,
    val subtitle: String,
    val startColor: Color,
    val endColor: Color,
    val icon: ImageVector
)

@Composable
fun HomeScreen(
    settings: AppSettingsEntity,
    themeMode: ThemeMode,
    offers: List<OfferItem>,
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
    val isFiltering = searchQuery.isNotBlank() || selectedTag != "الكل"

    val heroBanners = remember(settings.restaurantName, settings.tagline, activeTimeOffers) {
        listOf(
            HeroBannerData(
                badge = "أهلاً بكم",
                title = settings.restaurantName,
                subtitle = settings.tagline.ifBlank { "طعم أصيل .. جودة عالية يومياً" },
                startColor = Color(0xFF174534),
                endColor = Color(0xFF0A1B14),
                icon = Icons.Rounded.LocalFireDepartment
            ),
            HeroBannerData(
                badge = activeTimeOffers.firstOrNull()?.title ?: "عروض اليوم",
                title = activeTimeOffers.firstOrNull()?.text ?: "وجبات عائلية ومشاوي على الفحم",
                subtitle = "اختر وجبتك وأرسل طلبك بسهولة",
                startColor = Color(0xFF8C4110),
                endColor = Color(0xFF2B1305),
                icon = Icons.Rounded.LocalOffer
            ),
            HeroBannerData(
                badge = "توصيل سريع",
                title = "طلبك يصلك ساخناً للبيت",
                subtitle = "تابع حالة الطلب وتواصل مع المحاسب والسائق",
                startColor = Color(0xFF5D2136),
                endColor = Color(0xFF200B13),
                icon = Icons.Rounded.DeliveryDining
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { heroBanners.size })
    LaunchedEffect(Unit) {
        while (true) {
            delay(4500)
            val next = (pagerState.currentPage + 1) % heroBanners.size
            pagerState.animateScrollToPage(next)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 3 else 2

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Brand Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        DreamCityLogoBadge(size = 50.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = settings.restaurantName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = FormatAndJson.formatArabicDate(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val homeCtx = androidx.compose.ui.platform.LocalContext.current
                        IconButton(
                            onClick = {
                                val waPart = if (settings.whatsappNumber.isNotBlank()) "?wa=${settings.whatsappNumber.filter { it.isDigit() }}" else ""
                                val link = com.example.data.cloud.DEFAULT_WEB_MENU_URL + waPart
                                ExternalIntents.shareText(
                                    homeCtx,
                                    "مشاركة رابط المنيو",
                                    "تصفح منيو ${settings.restaurantName} واطلب مباشرة من الرابط (بدون الحاجة لتثبيت التطبيق):\n$link"
                                )
                            },
                            modifier = Modifier.testTag("share_menu_link_button")
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Rounded.Share,
                                contentDescription = "مشاركة رابط المنيو",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onCycleTheme,
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "تغيير الجو (${themeMode.labelAr})",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onOpenTableChat,
                            modifier = Modifier.testTag("table_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = "راسل الكاشير",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Search bar & Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("ابحث عن وجبة أو قسم…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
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
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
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
                // Hero Auto-Slider Banner
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        HorizontalPager(
                            state = pagerState,
                            pageSpacing = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(166.dp)
                        ) { page ->
                            val banner = heroBanners[page]
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Brush.linearGradient(listOf(banner.startColor, banner.endColor)))
                                        .padding(20.dp)
                                ) {
                                    Icon(
                                        imageVector = banner.icon,
                                        contentDescription = null,
                                        tint = Color(0xFFFFC04D).copy(alpha = 0.22f),
                                        modifier = Modifier
                                            .size(120.dp)
                                            .align(Alignment.CenterEnd)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth(0.82f)
                                            .align(Alignment.CenterStart)
                                    ) {
                                        Surface(
                                            color = Color(0xFFFFA500),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                text = banner.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF17110A),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = banner.title,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color(0xFFFFF8ED),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = banner.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFFFFD88A),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(heroBanners.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .height(7.dp)
                                        .width(if (active) 24.dp else 7.dp)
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

                // 2x2 Quick Actions
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(
                                title = "الأكثر طلباً",
                                subtitle = "أفضل الأصناف",
                                icon = Icons.Rounded.LocalFireDepartment,
                                accentColor = Color(0xFFE8600F),
                                onClick = { scope.launch { listState.animateScrollToItem(4) } },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                title = "أقسام المنيو",
                                subtitle = "${categoriesWithCount.size} قسم",
                                icon = Icons.Rounded.GridView,
                                accentColor = MaterialTheme.colorScheme.primary,
                                onClick = { scope.launch { listState.animateScrollToItem(6) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(
                                title = "الكاشير الذكي",
                                subtitle = "اقترح لي وجبة",
                                icon = Icons.Rounded.AutoAwesome,
                                accentColor = Color(0xFF9C27B0),
                                onClick = onOpenSmartPicker,
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                title = "راسل الكاشير",
                                subtitle = "طلب من الطاولة",
                                icon = Icons.Rounded.ChatBubbleOutline,
                                accentColor = Color(0xFF2E7D32),
                                onClick = onOpenTableChat,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Offers Strip
                if (activeTimeOffers.isNotEmpty() || offers.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(activeTimeOffers) { o ->
                                OfferPillCard(
                                    title = o.title,
                                    text = o.text,
                                    isTimeOffer = true
                                )
                            }
                            items(offers) { o ->
                                OfferPillCard(
                                    title = o.title,
                                    text = o.text,
                                    isTimeOffer = false
                                )
                            }
                        }
                    }
                }

                // Popular Dishes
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
                                    modifier = Modifier.width(172.dp)
                                )
                            }
                        }
                    }
                }

                // Menu Categories Header
                item {
                    SectionHeader(title = "منيو المطعم")
                }

                // Menu Categories Grid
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

                // Footer
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = "شكراً لزيارتكم ${settings.restaurantName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "الجو الحالي: ${themeMode.labelAr} • اضغط أيقونة الألوان للتبديل",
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

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier.heightIn(min = 70.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OfferPillCard(
    title: String,
    text: String,
    isTimeOffer: Boolean
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isTimeOffer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isTimeOffer) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.width(236.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isTimeOffer) Icons.Rounded.Schedule else Icons.Rounded.LocalOffer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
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
