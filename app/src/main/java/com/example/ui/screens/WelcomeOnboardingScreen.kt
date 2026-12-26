package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandEmeraldSoft
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeSoft
import kotlinx.coroutines.launch

@Composable
fun WelcomeOnboardingScreen(
    restaurantName: String = "مطاعم دريم سيتي",
    tagline: String = "طعم أصيل .. جودة عالية",
    onStartOrdering: () -> Unit,
    onGoogleSignIn: () -> Unit
) {
    val contentAlpha = remember { Animatable(0f) }
    val heroScale = remember { Animatable(0.92f) }

    LaunchedEffect(Unit) {
        launch {
            heroScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        launch {
            contentAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = 500.dp)
                .align(Alignment.Center)
        ) {
            // Top subtle restaurant emblem row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .alpha(contentAlpha.value)
                    .padding(bottom = 18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.5.dp, BrandEmerald.copy(alpha = 0.25f), CircleShape)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_dream_city),
                        contentDescription = stringResource(id = R.string.logo_content_desc),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = restaurantName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = BrandEmerald
                    )
                    Text(
                        text = tagline.ifBlank { "طعم أصيل .. جودة عالية" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Arched luxury hero food showcase with floating pill badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .alpha(contentAlpha.value),
                contentAlignment = Alignment.Center
            ) {
                // Soft emerald & orange ambient backdrop circle
                Box(
                    modifier = Modifier
                        .size(278.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(BrandEmeraldSoft, BrandOrangeSoft.copy(alpha = 0.55f), Color.Transparent)
                            )
                        )
                )

                // Arched framed photo
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(276.dp)
                        .shadow(16.dp, RoundedCornerShape(topStart = 140.dp, topEnd = 140.dp, bottomStart = 28.dp, bottomEnd = 28.dp), ambientColor = BrandEmerald.copy(alpha = 0.2f), spotColor = BrandEmerald.copy(alpha = 0.16f))
                        .clip(RoundedCornerShape(topStart = 140.dp, topEnd = 140.dp, bottomStart = 28.dp, bottomEnd = 28.dp))
                        .border(
                            width = 3.dp,
                            color = Color.White,
                            shape = RoundedCornerShape(topStart = 140.dp, topEnd = 140.dp, bottomStart = 28.dp, bottomEnd = 28.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_yemeni_hero_feast),
                        contentDescription = "وليمة يمنية فاخرة من $restaurantName",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.65f to Color.Transparent,
                                    1.0f to Color(0x66064E3B)
                                )
                            )
                    )
                }

                // Floating orange delivery pill
                Surface(
                    color = Color.White,
                    shadowElevation = 6.dp,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, BrandOrange.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 6.dp, bottom = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(BrandOrangeSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeliveryDining,
                                contentDescription = null,
                                tint = BrandOrange,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = "توصيل سريع 35 د",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Floating emerald freshness pill
                Surface(
                    color = Color.White,
                    shadowElevation = 6.dp,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 6.dp, top = 26.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = BrandEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "طازج يومياً",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrandEmerald
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Headline & Subtitle
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(contentAlpha.value)
            ) {
                Text(
                    text = "أشهى الأكلات اليمنية والمشويات لباب بيتك",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        lineHeight = 36.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "تصفح المنيو الفاخر، اطلب خلال ثوانٍ، وتابع وصول وجبتك ساخنة لحظة بلحظة.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Trust strip chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.alpha(contentAlpha.value)
            ) {
                Surface(
                    color = BrandEmeraldSoft,
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdded,
                            contentDescription = null,
                            tint = BrandEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "بياناتك تُحفظ تلقائياً",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandEmerald
                        )
                    }
                }
                Surface(
                    color = BrandOrangeSoft,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "بدون تسجيل معقد",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrandOrange,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))
            Spacer(modifier = Modifier.height(24.dp))

            // Primary Emerald CTA: ابدأ الطلب
            Button(
                onClick = onStartOrdering,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandEmerald,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .alpha(contentAlpha.value)
                    .testTag("welcome_start_order_button")
            ) {
                Text(
                    text = "ابدأ الطلب",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Secondary Outlined Google Sign-In CTA
            OutlinedButton(
                onClick = onGoogleSignIn,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .alpha(contentAlpha.value)
                    .testTag("welcome_google_signin_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Login,
                    contentDescription = null,
                    tint = BrandOrange,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "تسجيل الدخول بحساب Google",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "يمكنك التصفح والطلب كزائر فوراً • نطلب تسجيل الدخول فقط عند إرسال طلب مباشر",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(contentAlpha.value)
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
