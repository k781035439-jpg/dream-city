package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.MenuItemEntity
import com.example.data.model.ThemeMode
import com.example.util.FormatAndJson
import kotlinx.coroutines.delay

// Authentic Sadu Woven Carpet Color Tokens
object SaduPalette {
    val CrimsonBase = Color(0xFF8C1D18)
    val CrimsonDeep = Color(0xFF5D110E)
    val CrimsonWarm = Color(0xFFA6261E)
    val SaffronGold = Color(0xFFF7C948)
    val SaffronRich = Color(0xFFE5AC28)
    val CreamIvory = Color(0xFFF7EFE1)
    val WovenBlack = Color(0xFF18110F)
    val DarkOverlay = Color(0xE0140806)
    val PlateRimCeramic = Color(0xFFEDE5D8)
    val PlateRimBrass = Color(0xFFDAA53A)
    val PlateShadow = Color(0x8A1A0503)

    fun gradientFor(themeMode: ThemeMode): List<Color> = when (themeMode) {
        ThemeMode.NIGHT -> listOf(Color(0xFF6B1410), Color(0xFF8F1F19), Color(0xFF6E1511))
        ThemeMode.DAY -> listOf(Color(0xFF7B1B16), Color(0xFFA1261E), Color(0xFF751914))
        ThemeMode.PARTY -> listOf(Color(0xFF420D14), Color(0xFF6E161E), Color(0xFF3A0B11))
    }
}

/**
 * Full-bleed woven crimson Sadu carpet background with subtle warp/weft threads
 * and subtle ambient lighting matching the overhead Yemeni/Saudi "Sofra" spread.
 */
@Composable
fun SaduCarpetBackground(
    themeMode: ThemeMode,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = remember(themeMode) { SaduPalette.gradientFor(themeMode) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors))
    ) {
        // Subtle woven warp/weft textile lines + warm overhead spotlight
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 12f
            val threadColorLight = Color(0x0DFFF3DC)
            val threadColorDark = Color(0x14000000)

            var y = 0f
            var row = 0
            while (y < size.height) {
                drawLine(
                    color = if (row % 2 == 0) threadColorLight else threadColorDark,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f
                )
                y += step
                row++
            }
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = Color(0x08000000),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.2f
                )
                x += 22f
            }

            // Warm overhead lamp glow right over the center of the Sofra table
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x28FFD88A), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = size.maxDimension * 0.62f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.42f),
                radius = size.maxDimension * 0.62f
            )
            // Soft outer vignette so the carpet feels rich and dimensional
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color(0x550E0403),
                    0.18f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1.0f to Color(0x700E0403)
                ),
                size = size
            )
        }
        content()
    }
}

/**
 * Razor-sharp geometric Sadu woven ribbon divider drawn procedurally in Canvas:
 * black & cream border dashes + repeating crimson/ivory/gold diamond triangles.
 */
@Composable
fun SaduBandDivider(
    modifier: Modifier = Modifier,
    height: Dp = 28.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        val edgeH = h * 0.14f
        val dashW = 14f

        // Base dark woven strap
        drawRect(color = SaduPalette.WovenBlack, size = Size(w, h))

        // Top and bottom dashed ivory/crimson trim lines
        var dx = 0f
        var toggle = false
        while (dx < w) {
            val c = if (toggle) SaduPalette.CreamIvory else SaduPalette.CrimsonWarm
            drawRect(color = c, topLeft = Offset(dx, 0f), size = Size(dashW, edgeH))
            drawRect(color = c, topLeft = Offset(dx, h - edgeH), size = Size(dashW, edgeH))
            dx += dashW
            toggle = !toggle
        }

        // Inner cream rail
        val innerTop = edgeH + 2f
        val innerBottom = h - edgeH - 2f
        val innerH = (innerBottom - innerTop).coerceAtLeast(4f)
        val centerY = (innerTop + innerBottom) / 2f

        drawLine(
            color = SaduPalette.SaffronGold.copy(alpha = 0.7f),
            start = Offset(0f, innerTop),
            end = Offset(w, innerTop),
            strokeWidth = 2f
        )
        drawLine(
            color = SaduPalette.SaffronGold.copy(alpha = 0.7f),
            start = Offset(0f, innerBottom),
            end = Offset(w, innerBottom),
            strokeWidth = 2f
        )

        // Repeating authentic Sadu diamonds & side triangles
        val tileW = h * 1.45f
        val count = (w / tileW).toInt() + 2
        val halfTile = tileW / 2f
        val dy = innerH * 0.42f

        for (i in 0 until count) {
            val cx = i * tileW
            val diamond = Path().apply {
                moveTo(cx, centerY - dy)
                lineTo(cx + halfTile * 0.65f, centerY)
                lineTo(cx, centerY + dy)
                lineTo(cx - halfTile * 0.65f, centerY)
                close()
            }
            drawPath(
                path = diamond,
                color = if (i % 2 == 0) SaduPalette.CreamIvory else SaduPalette.SaffronGold
            )
            val innerDiamond = Path().apply {
                moveTo(cx, centerY - dy * 0.52f)
                lineTo(cx + halfTile * 0.34f, centerY)
                lineTo(cx, centerY + dy * 0.52f)
                lineTo(cx - halfTile * 0.34f, centerY)
                close()
            }
            drawPath(
                path = innerDiamond,
                color = if (i % 2 == 0) SaduPalette.CrimsonBase else SaduPalette.WovenBlack
            )
            drawCircle(
                color = SaduPalette.SaffronGold,
                radius = 3f,
                center = Offset(cx + halfTile, centerY)
            )
        }
    }
}

/**
 * Overhead circular ceramic/brass plate resting on the Sadu carpet,
 * matching the signature look from the reference video.
 */
@Composable
fun SofraPlateItem(
    dish: MenuItemEntity,
    plateSize: Dp,
    isHero: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "plate_press_scale"
    )
    val rimColor = if (isHero) SaduPalette.PlateRimBrass else SaduPalette.PlateRimCeramic
    val rimWidth = if (isHero) 4.dp else 3.dp
    val priceText = remember(dish.price) {
        FormatAndJson.formatPrice(dish.price)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("sofra_plate_${dish.id}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(plateSize)
                .shadow(
                    elevation = if (isHero) 18.dp else 11.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(CircleShape)
                .background(rimColor)
                .border(
                    width = if (isHero) 2.dp else 1.dp,
                    color = if (isHero) Color(0xFFFDE6A0) else Color(0xFFD6CEC0),
                    shape = CircleShape
                )
                .padding(rimWidth)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(
                        width = 1.dp,
                        color = Color(0x38000000),
                        shape = CircleShape
                    )
            ) {
                DishImage(
                    imagePath = dish.imageUri,
                    category = dish.category,
                    contentDescription = dish.name,
                    dishName = dish.name,
                    modifier = Modifier.fillMaxSize()
                )
                // Soft rim sheen so the dish looks genuinely photographed overhead in a round plate
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                0.0f to Color.Transparent,
                                0.78f to Color.Transparent,
                                1.0f to Color(0x45000000)
                            )
                        )
                )
                if (!dish.isAvailable) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xA6000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "نفد",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        // Crisp saffron/ivory label + bold price directly on the Sadu fabric
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .width(plateSize + 18.dp)
                .background(Color(0x4D1A0604), RoundedCornerShape(10.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = dish.name,
                style = if (isHero) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = SaduPalette.CreamIvory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = priceText,
                style = if (isHero) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                color = SaduPalette.SaffronGold,
                maxLines = 1
            )
        }
    }
}

/**
 * Dramatic zoomed-in Dish Spotlight overlay matching frames 00:04 - 00:16 of the video:
 * darkened Sadu backdrop, large overhead circular plate with spring zoom, giant saffron title & price,
 * selectable related dishes/sizes, and bright saffron "ضيفه للطلب" pill button.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SofraDishSpotlightDialog(
    initialDish: MenuItemEntity,
    relatedVariants: List<MenuItemEntity>,
    cartCount: Int,
    cartSubtotal: Int,
    onAddToCart: (MenuItemEntity) -> Unit,
    onOpenCart: () -> Unit,
    onDismiss: () -> Unit
) {
    val variantList = remember(initialDish.id, relatedVariants) {
        val merged = (listOf(initialDish) + relatedVariants.filter { it.id != initialDish.id }).take(7)
        merged
    }
    var activeIndex by remember(initialDish.id) { mutableStateOf(0) }
    val activeDish = variantList.getOrElse(activeIndex) { initialDish }
    var justAdded by remember(activeDish.id) { mutableStateOf(false) }

    LaunchedEffect(justAdded) {
        if (justAdded) {
            delay(1000)
            justAdded = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SaduPalette.DarkOverlay)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            // Subtle woven Sadu band behind the zoomed dish
            SaduBandDivider(
                height = 24.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 66.dp)
            )
            SaduBandDivider(
                height = 24.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
            )

            // Main Spotlight Content (stops background click propagation)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(horizontal = 18.dp, vertical = 18.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top action row: "السفرة كاملة" + saffron "طلبك" cart pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onOpenCart,
                        color = SaduPalette.SaffronGold,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("spotlight_cart_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = "فتح السلة",
                                tint = SaduPalette.WovenBlack,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (cartCount == 0) "طلبك فاضي"
                                else "طلبك: $cartCount • ${FormatAndJson.formatPrice(cartSubtotal)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = SaduPalette.WovenBlack
                            )
                        }
                    }

                    Surface(
                        onClick = onDismiss,
                        color = Color(0xCC24100C),
                        border = BorderStroke(1.dp, SaduPalette.SaffronGold.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("spotlight_back_to_sofra")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "السفرة كاملة",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = SaduPalette.CreamIvory
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(34.dp))

                // Zoomed circular ceramic plate with prev/next arrows
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (variantList.size > 1) {
                        IconButton(
                            onClick = {
                                activeIndex = if (activeIndex <= 0) variantList.lastIndex else activeIndex - 1
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0x9926100D))
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "الطبق السابق",
                                tint = SaduPalette.SaffronGold
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    AnimatedContent(
                        targetState = activeDish,
                        transitionSpec = {
                            (fadeIn() + scaleIn(
                                initialScale = 0.78f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                            )) togetherWith fadeOut()
                        },
                        label = "spotlight_plate_transition"
                    ) { dish ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(238.dp)
                                .shadow(26.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                                .clip(CircleShape)
                                .background(SaduPalette.PlateRimBrass)
                                .border(2.5.dp, Color(0xFFFDE6A0), CircleShape)
                                .padding(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            ) {
                                DishImage(
                                    imagePath = dish.imageUri,
                                    category = dish.category,
                                    contentDescription = dish.name,
                                    dishName = dish.name,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    if (variantList.size > 1) {
                        IconButton(
                            onClick = {
                                activeIndex = if (activeIndex >= variantList.lastIndex) 0 else activeIndex + 1
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0x9926100D))
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "الطبق التالي",
                                tint = SaduPalette.SaffronGold
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Dramatic Saffron Arabic Dish Name & Huge Price
                Text(
                    text = activeDish.name,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Black,
                    color = SaduPalette.SaffronGold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = FormatAndJson.formatPrice(activeDish.price),
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        color = SaduPalette.CreamIvory
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ريال",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SaduPalette.SaffronGold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                if (activeDish.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = activeDish.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SaduPalette.CreamIvory.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                // Variant / Related Dishes Selector Chips (matches video frames 00:04-00:09)
                if (variantList.size > 1) {
                    Spacer(modifier = Modifier.height(18.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        variantList.forEachIndexed { idx, variant ->
                            val selected = idx == activeIndex
                            Surface(
                                onClick = { activeIndex = idx },
                                color = if (selected) SaduPalette.SaffronGold else Color(0x9926120D),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (selected) SaduPalette.SaffronGold else SaduPalette.CreamIvory.copy(alpha = 0.35f)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = variant.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) SaduPalette.WovenBlack else SaduPalette.CreamIvory,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = FormatAndJson.formatPrice(variant.price),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = if (selected) SaduPalette.CrimsonDeep else SaduPalette.SaffronGold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Vibrant Saffron "ضيفه للطلب" CTA Pill
                Button(
                    onClick = {
                        onAddToCart(activeDish)
                        justAdded = true
                    },
                    enabled = activeDish.isAvailable,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (justAdded) Color(0xFF22C55E) else SaduPalette.SaffronGold,
                        contentColor = if (justAdded) Color.White else SaduPalette.WovenBlack
                    ),
                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .heightIn(min = 54.dp)
                        .testTag("spotlight_add_to_order_button")
                ) {
                    Icon(
                        imageVector = if (justAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            !activeDish.isAvailable -> "غير متوفر حالياً"
                            justAdded -> "تمت الإضافة للسفرة ✓"
                            else -> "ضيفه للطلب"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

/**
 * Floating horizontal category filter bar styled directly after the video's bottom strip:
 * active chip turns bright crisp white with deep crimson text.
 */
@Composable
fun SaduCategoryStripBar(
    sections: List<String>,
    selectedSection: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.35f to Color(0xC91A0604),
                    1.0f to Color(0xF0140503)
                )
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        sections.forEach { label ->
            val selected = label == selectedSection
            Surface(
                onClick = { onSelect(label) },
                color = if (selected) Color.White else Color(0xB3280B08),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) Color.White else SaduPalette.SaffronGold.copy(alpha = 0.45f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sofra_tab_$label")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selected) SaduPalette.CrimsonDeep else SaduPalette.CreamIvory,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
