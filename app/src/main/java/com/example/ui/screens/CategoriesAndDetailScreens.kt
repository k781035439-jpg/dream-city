package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.MenuItemEntity
import com.example.data.model.DreamCityCatalog
import com.example.ui.components.CategoryCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HorizontalDishCard
import com.example.ui.components.SectionHeader

@Composable
fun CategoriesScreen(
    categoriesWithCount: List<Pair<String, Int>>,
    totalItemsCount: Int,
    onOpenCategory: (String) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 3 else 2
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column {
                    SectionHeader(title = "أقسام المنيو")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${categoriesWithCount.size} قسماً • $totalItemsCount صنفاً طازجاً",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            val rows = categoriesWithCount.chunked(columns)
            items(rows) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { (catName, count) ->
                        CategoryCard(
                            categoryName = catName,
                            itemCount = count,
                            onClick = { onOpenCategory(catName) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun CategoryDetailScreen(
    categoryName: String,
    items: List<MenuItemEntity>,
    onBack: () -> Unit,
    onDishClick: (MenuItemEntity) -> Unit,
    onAddToCart: (MenuItemEntity) -> Unit,
    cartQuantities: Map<Int, Int> = emptyMap(),
    onUpdateCartQty: ((Int, Int) -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    val visual = remember(categoryName) { DreamCityCatalog.visualFor(categoryName) }
    var localSearch by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf("الكل") }
    val filtered = remember(items, localSearch, sortMode) {
        val q = localSearch.trim()
        val base = if (q.isEmpty()) items
        else items.filter { it.name.contains(q, ignoreCase = true) || it.description.contains(q, ignoreCase = true) }
        when (sortMode) {
            "مميز" -> base.filter { it.isPopular || it.tags.contains("مميز") || it.tags.contains("يمني أصيل") }
            "الأقل سعراً" -> base.sortedBy { it.price }
            "الأعلى سعراً" -> base.sortedByDescending { it.price }
            else -> base
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 2 else 1

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                val heroRes = remember(categoryName) { com.example.ui.components.categoryFoodDrawableRes(categoryName) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(158.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(
                            width = 0.75.dp,
                            color = MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(20.dp)
                        )
                        .background(Brush.linearGradient(listOf(visual.startColor, visual.endColor)))
                ) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(id = heroRes),
                        contentDescription = categoryName,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.40f to Color.Transparent,
                                    0.72f to Color(0x9E0E0E11),
                                    1.0f to Color(0xEB0E0E11)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("category_back_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(Color(0xB80E0E11)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "رجوع",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Surface(
                                color = Color(0xB80E0E11),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${items.size} صنف",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
                            Text(
                                text = categoryName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = visual.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = localSearch,
                        onValueChange = { localSearch = it },
                        placeholder = { Text("ابحث داخل قسم $categoryName…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        trailingIcon = {
                            if (localSearch.isNotEmpty()) {
                                IconButton(onClick = { localSearch = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "مسح")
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
                        modifier = Modifier.fillMaxWidth()
                    )
                    val sortOptions = listOf("الكل", "مميز", "الأقل سعراً", "الأعلى سعراً")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(sortOptions) { option ->
                            val selected = sortMode == option
                            FilterChip(
                                selected = selected,
                                onClick = { sortMode = option },
                                label = {
                                    Text(
                                        option,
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
                                    .testTag("category_sort_$option")
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.SearchOff,
                        title = "لا توجد أصناف مطابقة",
                        subtitle = "جرّب البحث بكلمة أخرى داخل هذا القسم"
                    )
                }
            } else {
                if (columns == 1) {
                    items(filtered, key = { it.id }) { dish ->
                        HorizontalDishCard(
                            item = dish,
                            qtyInCart = cartQuantities[dish.id] ?: 0,
                            onClick = { onDishClick(dish) },
                            onAddClick = { onAddToCart(dish) },
                            onUpdateQty = onUpdateCartQty?.let { cb -> { delta -> cb(dish.id, delta) } }
                        )
                    }
                } else {
                    val rows = filtered.chunked(columns)
                    items(rows) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { dish ->
                                HorizontalDishCard(
                                    item = dish,
                                    qtyInCart = cartQuantities[dish.id] ?: 0,
                                    onClick = { onDishClick(dish) },
                                    onAddClick = { onAddToCart(dish) },
                                    onUpdateQty = onUpdateCartQty?.let { cb -> { delta -> cb(dish.id, delta) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
