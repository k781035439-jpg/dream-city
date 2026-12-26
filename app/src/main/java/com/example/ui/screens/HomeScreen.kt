package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cloud.DEFAULT_WEB_MENU_URL
import com.example.data.local.AppSettingsEntity
import com.example.data.local.MenuItemEntity
import com.example.data.model.OfferItem
import com.example.data.model.ThemeMode
import com.example.data.model.TimeOfferItem
import com.example.ui.components.DreamCityLogoBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SaduBandDivider
import com.example.ui.components.SaduCarpetBackground
import com.example.ui.components.SaduCategoryStripBar
import com.example.ui.components.SaduPalette
import com.example.ui.components.SofraDishSpotlightDialog
import com.example.ui.components.SofraPlateItem
import com.example.util.ExternalIntents
import com.example.util.FormatAndJson

private const val SECTION_ALL = "السفرة كاملة"
private const val SECTION_POPULAR_STEWS = "الشعبيات والإيدام"
private const val SECTION_MEATS = "اللحوم والولائم"
private const val SECTION_CHICKEN_GRILLS = "الدجاج والمشويات"
private const val SECTION_RICE_SIDES = "الأرز والمقبلات"
private const val SECTION_SWEETS_DRINKS = "الحلا والمشروبات"

private val SOFRA_SECTIONS = listOf(
    SECTION_ALL,
    SECTION_MEATS,
    SECTION_CHICKEN_GRILLS,
    SECTION_POPULAR_STEWS,
    SECTION_RICE_SIDES,
    SECTION_SWEETS_DRINKS
)

@OptIn(ExperimentalLayoutApi::class)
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
    onOpenCart: () -> Unit = {}
) {
    val context = LocalContext.current
    val sourceItems = remember(allMenuItems, popularItems, filteredItems) {
        when {
            allMenuItems.isNotEmpty() -> allMenuItems
            filteredItems.isNotEmpty() -> filteredItems
            else -> popularItems
        }
    }

    var selectedSection by remember { mutableStateOf(SECTION_ALL) }
    var searchExpanded by remember { mutableStateOf(false) }
    var spotlightDish by remember { mutableStateOf<MenuItemEntity?>(null) }

    val grouped = remember(sourceItems) { buildSofraGroups(sourceItems) }
    val isFiltering = searchQuery.isNotBlank() || selectedTag != "الكل"

    SaduCarpetBackground(themeMode = themeMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar floating cleanly on the crimson Sadu table (mirrors video header)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0xCC180604),
                                0.8f to Color(0x66180604),
                                1.0f to Color.Transparent
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // RTL start (Right): Saffron Brand Title + Logo Emblem
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        DreamCityLogoBadge(size = 38.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = settings.restaurantName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = SaduPalette.SaffronGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (settings.deliveryEnabled) "سفرة دريم سيتي • توصيل متاح" else "سفرة دريم سيتي",
                                style = MaterialTheme.typography.labelSmall,
                                color = SaduPalette.CreamIvory.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // RTL end (Left): Search toggle + Saffron "طلبك" Cart Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { searchExpanded = !searchExpanded },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0x66220906))
                                .testTag("sofra_search_toggle")
                        ) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "بحث في السفرة",
                                tint = SaduPalette.SaffronGold,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Surface(
                            onClick = onOpenCart,
                            color = SaduPalette.SaffronGold,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("sofra_cart_pill")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingBag,
                                    contentDescription = "فتح السلة",
                                    tint = SaduPalette.WovenBlack,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (cartCount == 0) "طلبك فاضي"
                                    else "$cartCount • ${FormatAndJson.formatPrice(cartSubtotal)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Black,
                                    color = SaduPalette.WovenBlack,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Expandable sleek search & quick utility row (keeps the Sofra clean like the video!)
                AnimatedVisibility(
                    visible = searchExpanded || isFiltering,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xB8210806))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = {
                                Text(
                                    "ابحث عن مندي، سلتة، كنافة، كبده…",
                                    color = SaduPalette.CreamIvory.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = SaduPalette.SaffronGold)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "مسح", tint = SaduPalette.CreamIvory)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SaduPalette.SaffronGold,
                                unfocusedBorderColor = SaduPalette.SaffronGold.copy(alpha = 0.45f),
                                focusedTextColor = SaduPalette.CreamIvory,
                                unfocusedTextColor = SaduPalette.CreamIvory,
                                cursorColor = SaduPalette.SaffronGold,
                                focusedContainerColor = Color(0x88140504),
                                unfocusedContainerColor = Color(0x88140504)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_search_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SofraQuickUtilChip(
                                icon = Icons.Rounded.Share,
                                label = "مشاركة",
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
                                },
                                modifier = Modifier.weight(1f).testTag("share_menu_link_button")
                            )
                            SofraQuickUtilChip(
                                icon = Icons.Rounded.Palette,
                                label = themeMode.labelAr,
                                onClick = onCycleTheme,
                                modifier = Modifier.weight(1f).testTag("theme_toggle_button")
                            )
                            SofraQuickUtilChip(
                                icon = Icons.Rounded.ChatBubbleOutline,
                                label = "راسلنا",
                                onClick = onOpenTableChat,
                                modifier = Modifier.weight(1f).testTag("table_chat_button")
                            )
                        }
                    }
                }

                // Main Scrollable Sadu Sofra Spread OR Search Results OR Focused Section
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    val isWide = maxWidth >= 600.dp
                    val heroPlateSize = if (isWide) 172.dp else 138.dp
                    val medPlateSize = if (isWide) 118.dp else 94.dp
                    val smallPlateSize = if (isWide) 92.dp else 78.dp

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 86.dp)
                    ) {
                        when {
                            isFiltering -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "نتائج البحث (${filteredItems.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = SaduPalette.SaffronGold,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                if (filteredItems.isEmpty()) {
                                    EmptyStateView(
                                        icon = Icons.Rounded.SearchOff,
                                        title = "لم نجد طبقاً مطابقاً",
                                        subtitle = "جرّب كلمة أخرى مثل مندي أو سلتة أو كنافة",
                                        actionLabel = "إعادة ضبط البحث",
                                        onAction = {
                                            onSearchChange("")
                                            onTagSelect("الكل")
                                            searchExpanded = false
                                        }
                                    )
                                } else {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp)
                                    ) {
                                        filteredItems.take(60).forEach { dish ->
                                            SofraPlateItem(
                                                dish = dish,
                                                plateSize = medPlateSize,
                                                onClick = { spotlightDish = dish }
                                            )
                                        }
                                    }
                                }
                            }

                            selectedSection != SECTION_ALL -> {
                                val sectionItems = grouped[selectedSection].orEmpty()
                                val targetCat = when (selectedSection) {
                                    SECTION_POPULAR_STEWS -> "أكلات يمنية أصيلة"
                                    SECTION_MEATS -> "لحوم ودجاج ومشويات"
                                    SECTION_CHICKEN_GRILLS -> "لحوم ودجاج ومشويات"
                                    SECTION_RICE_SIDES -> "أرز"
                                    SECTION_SWEETS_DRINKS -> "حلويات ومثلجات"
                                    else -> "أكلات يمنية أصيلة"
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                SaduBandDivider(height = 22.dp)
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = selectedSection,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Black,
                                        color = SaduPalette.SaffronGold
                                    )
                                    Surface(
                                        onClick = { onOpenCategory(targetCat) },
                                        color = Color(0x99260B07),
                                        border = BorderStroke(1.dp, SaduPalette.SaffronGold.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "عرض الكل (${sectionItems.size})",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = SaduPalette.CreamIvory
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                ) {
                                    sectionItems.forEachIndexed { idx, dish ->
                                        SofraPlateItem(
                                            dish = dish,
                                            plateSize = if (idx == 0) heroPlateSize * 0.85f else medPlateSize,
                                            isHero = idx == 0,
                                            onClick = { spotlightDish = dish }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(18.dp))
                                SaduBandDivider(height = 22.dp)
                            }

                            else -> {
                                // === FULL ICONIC SADU SOFRA SPREAD (matching the video!) ===

                                // ROW 1: Small traditional bowls row ("الشعبيات والإيدام")
                                val stews = grouped[SECTION_POPULAR_STEWS].orEmpty()
                                if (stews.isNotEmpty()) {
                                    SofraSectionCaption(
                                        title = SECTION_POPULAR_STEWS,
                                        onSeeAll = { selectedSection = SECTION_POPULAR_STEWS }
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(stews.take(12), key = { "stew_${it.id}" }) { dish ->
                                            SofraPlateItem(
                                                dish = dish,
                                                plateSize = smallPlateSize,
                                                onClick = { spotlightDish = dish }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }

                                // Upper Geometric Sadu Woven Ribbon
                                SaduBandDivider(height = 26.dp)
                                Spacer(modifier = Modifier.height(10.dp))

                                // ROW 2: HERO CENTER FEAST + FLANKING ROYAL MEAT PLATTERS
                                val meats = grouped[SECTION_MEATS].orEmpty()
                                if (meats.isNotEmpty()) {
                                    val heroDish = remember(meats) {
                                        meats.firstOrNull { it.name.contains("ذبيحة") || it.name.contains("زربيان") }
                                            ?: meats.maxByOrNull { it.price }
                                            ?: meats.first()
                                    }
                                    val sideMeats = remember(meats, heroDish) {
                                        meats.filter { it.id != heroDish.id }
                                    }

                                    // Center Showcase Row (Right plate - HERO BIG BRASS PLATE - Left plate)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        sideMeats.getOrNull(0)?.let { rightDish ->
                                            SofraPlateItem(
                                                dish = rightDish,
                                                plateSize = medPlateSize,
                                                onClick = { spotlightDish = rightDish }
                                            )
                                        }
                                        SofraPlateItem(
                                            dish = heroDish,
                                            plateSize = heroPlateSize,
                                            isHero = true,
                                            onClick = { spotlightDish = heroDish }
                                        )
                                        sideMeats.getOrNull(1)?.let { leftDish ->
                                            SofraPlateItem(
                                                dish = leftDish,
                                                plateSize = medPlateSize,
                                                onClick = { spotlightDish = leftDish }
                                            )
                                        }
                                    }

                                    // Extra meat platters scrollable right beneath
                                    if (sideMeats.size > 2) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(sideMeats.drop(2).take(10), key = { "meat_${it.id}" }) { dish ->
                                                SofraPlateItem(
                                                    dish = dish,
                                                    plateSize = medPlateSize,
                                                    onClick = { spotlightDish = dish }
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                // Middle Geometric Sadu Woven Ribbon
                                SaduBandDivider(height = 24.dp)

                                // ROW 3: Chicken & Grills ("الدجاج والمشويات")
                                val grills = grouped[SECTION_CHICKEN_GRILLS].orEmpty()
                                if (grills.isNotEmpty()) {
                                    SofraSectionCaption(
                                        title = SECTION_CHICKEN_GRILLS,
                                        onSeeAll = { selectedSection = SECTION_CHICKEN_GRILLS }
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(grills.take(12), key = { "grill_${it.id}" }) { dish ->
                                            SofraPlateItem(
                                                dish = dish,
                                                plateSize = medPlateSize,
                                                onClick = { spotlightDish = dish }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                // ROW 4: Rice, Breads & Appetizers ("الأرز والمقبلات")
                                val riceSides = grouped[SECTION_RICE_SIDES].orEmpty()
                                if (riceSides.isNotEmpty()) {
                                    SofraSectionCaption(
                                        title = SECTION_RICE_SIDES,
                                        onSeeAll = { selectedSection = SECTION_RICE_SIDES }
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(riceSides.take(12), key = { "rice_${it.id}" }) { dish ->
                                            SofraPlateItem(
                                                dish = dish,
                                                plateSize = smallPlateSize + 6.dp,
                                                onClick = { spotlightDish = dish }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                // Lower Geometric Sadu Woven Ribbon
                                SaduBandDivider(height = 26.dp)

                                // ROW 5: Glowing Desserts, Pastries & Drinks ("الحلا والمشروبات")
                                val sweets = grouped[SECTION_SWEETS_DRINKS].orEmpty()
                                if (sweets.isNotEmpty()) {
                                    SofraSectionCaption(
                                        title = SECTION_SWEETS_DRINKS,
                                        onSeeAll = { selectedSection = SECTION_SWEETS_DRINKS }
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(sweets.take(14), key = { "sweet_${it.id}" }) { dish ->
                                            SofraPlateItem(
                                                dish = dish,
                                                plateSize = smallPlateSize,
                                                onClick = { spotlightDish = dish }
                                            )
                                        }
                                    }
                                }

                                // Compact Offers Ticker right above the bottom bar
                                val combinedOffers = (offers.map { it.title to it.text } +
                                    (if (timeOffers.isNotEmpty()) timeOffers else activeTimeOffers).map { it.title to it.text })
                                if (combinedOffers.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 12.dp)
                                    ) {
                                        combinedOffers.take(6).forEach { (t, d) ->
                                            Surface(
                                                onClick = onOpenSmartPicker,
                                                color = Color(0xAA210906),
                                                border = BorderStroke(1.dp, SaduPalette.SaffronGold.copy(alpha = 0.55f)),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .width(210.dp)
                                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                                ) {
                                                    Text(
                                                        text = t,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Black,
                                                        color = SaduPalette.SaffronGold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = d,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = SaduPalette.CreamIvory.copy(alpha = 0.85f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "اضغط على أي طبق للتكبير والطلب مباشرة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaduPalette.CreamIvory.copy(alpha = 0.72f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }

            // Bottom Floating Sadu Category Filter Strip (identical concept to video!)
            SaduCategoryStripBar(
                sections = SOFRA_SECTIONS,
                selectedSection = selectedSection,
                onSelect = { sec ->
                    selectedSection = sec
                    if (isFiltering) {
                        onSearchChange("")
                        onTagSelect("الكل")
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    // Zoomed-in Interactive Dish Spotlight Dialog
    spotlightDish?.let { active ->
        val related = remember(active.id, sourceItems) {
            findRelatedVariants(active, sourceItems)
        }
        SofraDishSpotlightDialog(
            initialDish = active,
            relatedVariants = related,
            cartCount = cartCount,
            cartSubtotal = cartSubtotal,
            onAddToCart = onAddToCart,
            onOpenCart = {
                spotlightDish = null
                onOpenCart()
            },
            onDismiss = { spotlightDish = null }
        )
    }
}

@Composable
private fun SofraSectionCaption(
    title: String,
    onSeeAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Black,
            color = SaduPalette.SaffronGold
        )
        Surface(
            onClick = onSeeAll,
            color = Color(0x661C0604),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.heightIn(min = 36.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "عرض الكل",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = SaduPalette.CreamIvory
                )
            }
        }
    }
}

@Composable
private fun SofraQuickUtilChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = Color(0x992D0E0A),
        border = BorderStroke(1.dp, SaduPalette.SaffronGold.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = SaduPalette.SaffronGold, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = SaduPalette.CreamIvory,
                maxLines = 1
            )
        }
    }
}

private fun buildSofraGroups(items: List<MenuItemEntity>): Map<String, List<MenuItemEntity>> {
    val stews = mutableListOf<MenuItemEntity>()
    val meats = mutableListOf<MenuItemEntity>()
    val chickenGrills = mutableListOf<MenuItemEntity>()
    val riceSides = mutableListOf<MenuItemEntity>()
    val sweetsDrinks = mutableListOf<MenuItemEntity>()

    items.forEach { item ->
        val n = item.name.lowercase()
        val c = item.category
        when {
            c.contains("حلويات") || c.contains("مشروبات") ||
                n.contains("عريكة") || n.contains("معصوب") || n.contains("بنت الصحن") ||
                n.contains("كنافة") || n.contains("مهلبية") || n.contains("شاي عدني") ->
                sweetsDrinks.add(item)

            n.contains("سلتة") || n.contains("سلته") || n.contains("فحسة") || n.contains("فحسه") ||
                n.contains("عقدة") || n.contains("عقده") || n.contains("برمة") || n.contains("برمه") ||
                n.contains("كبده") || n.contains("كبدة") || n.contains("فول") ||
                n.contains("قلابة") || n.contains("طفاية") || c.contains("فطور") ||
                c.contains("شوربات") ->
                stews.add(item)

            n.contains("ذبيحة") || n.contains("حنيذ") || n.contains("مدفون") ||
                (n.contains("مندي") && !n.contains("دجاج")) ||
                (n.contains("زربيان") && !n.contains("دجاج")) ||
                (n.contains("مضغوط") && n.contains("لحم")) ||
                n.contains("رأس غنم") || c.contains("بحريات") ->
                meats.add(item)

            c.contains("لحوم") || c.contains("شاورما") || c.contains("بيتزا") ||
                n.contains("دجاج") || n.contains("كباب") || n.contains("أوصال") ||
                n.contains("شيش") || n.contains("شواية") || n.contains("مظبي") ||
                n.contains("مضبي") || n.contains("فروج") ->
                chickenGrills.add(item)

            else -> riceSides.add(item)
        }
    }

    // Ensure every major section is visually balanced and rich even if a dish moved
    return mapOf(
        SECTION_POPULAR_STEWS to stews.sortedByDescending { it.isPopular },
        SECTION_MEATS to meats.sortedByDescending { it.price },
        SECTION_CHICKEN_GRILLS to chickenGrills.sortedByDescending { it.isPopular },
        SECTION_RICE_SIDES to riceSides.sortedByDescending { it.isPopular },
        SECTION_SWEETS_DRINKS to sweetsDrinks.sortedByDescending { it.isPopular }
    )
}

private fun findRelatedVariants(dish: MenuItemEntity, allItems: List<MenuItemEntity>): List<MenuItemEntity> {
    val keywords = listOf(
        "مندي", "حنيذ", "مدفون", "مضغوط", "زربيان", "برياني",
        "مظبي", "مضبي", "عقدة", "عقده", "سلتة", "سلته", "فحسة", "فحسه",
        "برمة", "كبده", "كبدة", "فول", "كباب", "شيش", "أوصال", "شواية",
        "فروج", "بروست", "شاورما", "بيتزا", "برجر", "عريكة", "معصوب",
        "بنت الصحن", "كنافة", "مهلبية", "بسبوسة", "بقلاوة", "عصير", "كوكتيل", "سمك"
    )
    val matchedKey = keywords.firstOrNull { dish.name.contains(it, ignoreCase = true) }
    val stemMatches = if (matchedKey != null) {
        allItems.filter { it.name.contains(matchedKey, ignoreCase = true) && it.id != dish.id }
    } else emptyList()

    val fallback = if (stemMatches.size < 3) {
        allItems.filter { it.category == dish.category && it.id != dish.id && it !in stemMatches }
    } else emptyList()

    return (stemMatches + fallback).take(6)
}
