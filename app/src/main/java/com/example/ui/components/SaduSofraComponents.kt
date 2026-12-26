package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.MenuItemEntity
import com.example.data.model.ThemeMode
import com.example.util.FormatAndJson
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

// Authentic Sadu Woven Carpet Color Tokens
object SaduPalette {
    val CrimsonBase = Color(0xFF8C1D18)
    val CrimsonDeep = Color(0xFF5D110E)
    val CrimsonWarm = Color(0xFFA6261E)
    val SaffronGold = Color(0xFFF7C948)
    val SaffronRich = Color(0xFFE5AC28)
    val CreamIvory = Color(0xFFF7EFE1)
    val WovenBlack = Color(0xFF18110F)
    val DarkOverlay = Color(0xE6140806)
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
 * and gently breathing overhead warm lamp lighting so the table feels alive.
 */
@Composable
fun SaduCarpetBackground(
    themeMode: ThemeMode,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = remember(themeMode) { SaduPalette.gradientFor(themeMode) }
    val lampTransition = rememberInfiniteTransition(label = "sofra_lamp")
    val lampPulse by lampTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lamp_pulse"
    )
    val lampShiftX by lampTransition.animateFloat(
        initialValue = 0.44f,
        targetValue = 0.56f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lamp_shift_x"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors))
    ) {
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

            // Gently swaying warm overhead lantern spotlight
            val center = Offset(size.width * lampShiftX, size.height * 0.38f)
            val radius = size.maxDimension * 0.60f * lampPulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x30FFD88A), Color(0x10FFD070), Color.Transparent),
                    center = center,
                    radius = radius
                ),
                center = center,
                radius = radius
            )

            // Soft outer vignette so the carpet feels rich and dimensional
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color(0x550E0403),
                    0.18f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1.0f to Color(0x750E0403)
                ),
                size = size
            )
        }
        content()
    }
}

/**
 * Animated 3D-shaded rolling Sadu carpet cylinder overlay that unfurls across the screen
 * whenever entering the Sofra or switching categories (mirrors frames 00:18 - 00:20 of the video).
 */
@Composable
fun SaduCarpetRollTransition(
    triggerKey: Any,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
        )
    }

    val p = progress.value
    if (p in 0.001f..0.999f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val rollX = w * p
            val rollWidth = (w * 0.16f).coerceIn(58f, 118f) * (1f - p * 0.25f)

            // Unrolled crimson carpet curtain trailing ahead of the cylinder
            if (rollX < w) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color(0xFF420A08),
                        0.08f to SaduPalette.CrimsonBase,
                        1f to SaduPalette.CrimsonDeep
                    ),
                    topLeft = Offset(rollX, 0f),
                    size = Size(w - rollX, h)
                )
                // Horizontal woven stripes across the unrolling cover
                var sy = h * 0.12f
                while (sy < h * 0.92f) {
                    drawRect(
                        color = SaduPalette.WovenBlack.copy(alpha = 0.72f),
                        topLeft = Offset(rollX, sy),
                        size = Size(w - rollX, 18f)
                    )
                    drawRect(
                        color = SaduPalette.SaffronGold.copy(alpha = 0.65f),
                        topLeft = Offset(rollX, sy + 6f),
                        size = Size(w - rollX, 6f)
                    )
                    sy += h * 0.26f
                }
            }

            // Soft drop shadow cast to the left onto the newly revealed Sofra
            val shadowW = rollWidth * 0.85f
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    1f to Color(0x99080202)
                ),
                topLeft = Offset((rollX - shadowW).coerceAtLeast(0f), 0f),
                size = Size(shadowW.coerceAtMost(rollX), h)
            )

            // 3D Rolled Sadu Carpet Cylinder with woven diamond trim bands
            val cylLeft = rollX - rollWidth * 0.45f
            clipRect(left = cylLeft, top = 0f, right = cylLeft + rollWidth, bottom = h) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.0f to Color(0xFF3E0A08),
                        0.22f to Color(0xFFB32C22),
                        0.48f to Color(0xFFD23E30),
                        0.76f to Color(0xFF7D1611),
                        1.0f to Color(0xFF280504)
                    ),
                    topLeft = Offset(cylLeft, 0f),
                    size = Size(rollWidth, h)
                )
                // Wrapped Sadu bands spinning visually around the cylinder
                var bandY = h * 0.10f
                val bandH = 38f
                while (bandY < h) {
                    drawRect(
                        color = SaduPalette.WovenBlack.copy(alpha = 0.90f),
                        topLeft = Offset(cylLeft, bandY),
                        size = Size(rollWidth, bandH)
                    )
                    drawRect(
                        color = SaduPalette.SaffronGold.copy(alpha = 0.85f),
                        topLeft = Offset(cylLeft, bandY + 4f),
                        size = Size(rollWidth, 4f)
                    )
                    drawRect(
                        color = SaduPalette.SaffronGold.copy(alpha = 0.85f),
                        topLeft = Offset(cylLeft, bandY + bandH - 8f),
                        size = Size(rollWidth, 4f)
                    )
                    val cx = cylLeft + rollWidth * 0.5f
                    val cy = bandY + bandH * 0.5f
                    val diamond = Path().apply {
                        moveTo(cx, cy - 10f)
                        lineTo(cx + rollWidth * 0.28f, cy)
                        lineTo(cx, cy + 10f)
                        lineTo(cx - rollWidth * 0.28f, cy)
                        close()
                    }
                    drawPath(diamond, color = SaduPalette.CreamIvory.copy(alpha = 0.92f))
                    val inner = Path().apply {
                        moveTo(cx, cy - 5f)
                        lineTo(cx + rollWidth * 0.13f, cy)
                        lineTo(cx, cy + 5f)
                        lineTo(cx - rollWidth * 0.13f, cy)
                        close()
                    }
                    drawPath(inner, color = SaduPalette.CrimsonBase)
                    bandY += h * 0.26f
                }
            }
        }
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

        drawRect(color = SaduPalette.WovenBlack, size = Size(w, h))

        var dx = 0f
        var toggle = false
        while (dx < w) {
            val c = if (toggle) SaduPalette.CreamIvory else SaduPalette.CrimsonWarm
            drawRect(color = c, topLeft = Offset(dx, 0f), size = Size(dashW, edgeH))
            drawRect(color = c, topLeft = Offset(dx, h - edgeH), size = Size(dashW, edgeH))
            dx += dashW
            toggle = !toggle
        }

        val innerTop = edgeH + 2f
        val innerBottom = h - edgeH - 2f
        val innerH = (innerBottom - innerTop).coerceAtLeast(4f)
        val centerY = (innerTop + innerBottom) / 2f

        drawLine(
            color = SaduPalette.SaffronGold.copy(alpha = 0.72f),
            start = Offset(0f, innerTop),
            end = Offset(w, innerTop),
            strokeWidth = 2f
        )
        drawLine(
            color = SaduPalette.SaffronGold.copy(alpha = 0.72f),
            start = Offset(0f, innerBottom),
            end = Offset(w, innerBottom),
            strokeWidth = 2f
        )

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
 * Overhead circular ceramic/brass plate resting on the Sadu carpet with:
 * - staggered bouncy spring landing animation (`entranceIndex`, `animKey`)
 * - gentle breathing pulse & golden halo on the hero feast platter
 * - clean, non-truncated 2-line Arabic dish name + bold saffron price pill
 */
@Composable
fun SofraPlateItem(
    dish: MenuItemEntity,
    plateSize: Dp,
    isHero: Boolean = false,
    entranceIndex: Int = 0,
    animKey: Any = "default",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "plate_press_scale"
    )

    // Staggered spring entrance mirroring plates landing onto the unfurling carpet
    var revealed by remember(animKey, dish.id) { mutableStateOf(false) }
    LaunchedEffect(animKey, dish.id) {
        val staggerMs = (entranceIndex.coerceAtMost(14) * 42L) + 120L
        delay(staggerMs)
        revealed = true
    }

    val enterScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.45f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "plate_enter_scale"
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "plate_enter_alpha"
    )
    val enterRotation by animateFloatAsState(
        targetValue = if (revealed) 0f else if (entranceIndex % 2 == 0) -14f else 14f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "plate_enter_rot"
    )
    val enterOffsetY by animateFloatAsState(
        targetValue = if (revealed) 0f else -28f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "plate_enter_y"
    )

    // Subtle alive breathing scale for the royal hero platter
    val heroBreath = if (isHero) {
        val inf = rememberInfiniteTransition(label = "hero_plate_breath")
        inf.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.036f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero_breath_val"
        ).value
    } else 1f

    val rimColor = if (isHero) SaduPalette.PlateRimBrass else SaduPalette.PlateRimCeramic
    val rimWidth = if (isHero) 4.dp else 3.dp
    val priceText = remember(dish.price) { FormatAndJson.formatPrice(dish.price) }
    val labelWidth = plateSize + 14.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(labelWidth)
            .graphicsLayer {
                alpha = enterAlpha
                scaleX = enterScale * pressScale * heroBreath
                scaleY = enterScale * pressScale * heroBreath
                rotationZ = enterRotation
                translationY = enterOffsetY
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .testTag("sofra_plate_${dish.id}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(plateSize + if (isHero) 10.dp else 0.dp)
        ) {
            if (isHero) {
                // Soft warm golden halo behind the royal brass hero platter
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    SaduPalette.SaffronGold.copy(alpha = 0.42f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(plateSize)
                    .shadow(
                        elevation = if (isHero) 18.dp else 10.dp,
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
                                .background(Color(0xB8000000)),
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
        }

        Spacer(modifier = Modifier.height(5.dp))

        // Readable 2-line centered dish name + crisp saffron price pill (zero truncation!)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x66160503), RoundedCornerShape(10.dp))
                .padding(horizontal = 5.dp, vertical = 3.dp)
        ) {
            Text(
                text = dish.name,
                style = if (isHero) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = SaduPalette.CreamIvory,
                maxLines = 2,
                lineHeight = if (isHero) 16.sp else 13.5.sp,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(2.dp))
            Surface(
                color = if (isHero) SaduPalette.SaffronGold else SaduPalette.SaffronGold.copy(alpha = 0.22f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "$priceText ر.ي",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (isHero) 12.sp else 10.5.sp
                    ),
                    fontWeight = FontWeight.Black,
                    color = if (isHero) SaduPalette.WovenBlack else SaduPalette.SaffronGold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
    }
}

/**
 * Dramatic animated zoomed-in Dish Spotlight overlay matching frames 00:04 - 00:16 of the video:
 * darkened Sadu backdrop, pulsing golden halo behind the giant brass plate,
 * floating "+1" pop feedback when adding, bouncing saffron "طلبك" cart pill,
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
        (listOf(initialDish) + relatedVariants.filter { it.id != initialDish.id }).take(7)
    }
    var activeIndex by remember(initialDish.id) { mutableStateOf(0) }
    val activeDish = variantList.getOrElse(activeIndex) { initialDish }
    var justAdded by remember(activeDish.id) { mutableStateOf(false) }
    var popCounter by remember { mutableIntStateOf(0) }
    var showPlusOne by remember { mutableStateOf(false) }

    LaunchedEffect(justAdded) {
        if (justAdded) {
            delay(950)
            justAdded = false
        }
    }
    LaunchedEffect(popCounter) {
        if (popCounter > 0) {
            showPlusOne = true
            delay(650)
            showPlusOne = false
        }
    }

    // Continuous subtle golden halo pulse & gentle dish rotation shimmer
    val inf = rememberInfiniteTransition(label = "spotlight_ambient")
    val haloScale by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spotlight_halo_scale"
    )
    val cartPillScale by animateFloatAsState(
        targetValue = if (showPlusOne) 1.13f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "spotlight_cart_bounce"
    )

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
                            .scale(cartPillScale)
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

                Spacer(modifier = Modifier.height(28.dp))

                // Zoomed circular brass plate with animated golden aura + prev/next arrows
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

                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(258.dp)) {
                        // Pulsing warm golden aura behind the dish
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .scale(haloScale)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            SaduPalette.SaffronGold.copy(alpha = 0.45f),
                                            SaduPalette.CrimsonWarm.copy(alpha = 0.16f),
                                            Color.Transparent
                                        )
                                    ),
                                    shape = CircleShape
                                )
                        )

                        AnimatedContent(
                            targetState = activeDish,
                            transitionSpec = {
                                (fadeIn(tween(240)) + scaleIn(
                                    initialScale = 0.72f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                )) togetherWith fadeOut(tween(150))
                            },
                            label = "spotlight_plate_transition"
                        ) { dish ->
                            val spinAnim = remember(dish.id) { Animatable(-18f) }
                            LaunchedEffect(dish.id) {
                                spinAnim.animateTo(
                                    0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessLow
                                    )
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(234.dp)
                                    .graphicsLayer { rotationZ = spinAnim.value }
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

                        // Floating golden "+1" pop feedback
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showPlusOne,
                            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.5f),
                            exit = fadeOut(tween(260)) + slideOutVertically { -it },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-10).dp, y = 10.dp)
                        ) {
                            Surface(
                                color = Color(0xFF22C55E),
                                shape = CircleShape,
                                shadowElevation = 8.dp
                            ) {
                                Text(
                                    text = "+1",
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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

                Spacer(modifier = Modifier.height(18.dp))

                AnimatedContent(
                    targetState = activeDish,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                    label = "spotlight_text_transition"
                ) { dish ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = dish.name,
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
                                text = FormatAndJson.formatPrice(dish.price),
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
                        if (dish.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = dish.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SaduPalette.CreamIvory.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }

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

                Button(
                    onClick = {
                        onAddToCart(activeDish)
                        justAdded = true
                        popCounter++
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
                    0.35f to Color(0xD41A0604),
                    1.0f to Color(0xF5140503)
                )
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        sections.forEach { label ->
            val selected = label == selectedSection
            Surface(
                onClick = { onSelect(label) },
                color = if (selected) Color.White else Color(0xB8280B08),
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
