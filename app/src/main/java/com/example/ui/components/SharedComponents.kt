package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.KitchenMessageEntity
import com.example.data.local.MenuItemEntity
import com.example.data.model.CustomerTab
import com.example.data.model.DreamCityCatalog
import com.example.data.model.OrderStage
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.util.FormatAndJson
import com.example.util.ImageStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AtmosphereBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val bg = MaterialTheme.colorScheme.background
    val onBg = MaterialTheme.colorScheme.onBackground
    val glowPrimary = MaterialTheme.colorScheme.primary.copy(alpha = 0.035f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowPrimary, Color.Transparent),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.maxDimension * 0.48f
                    ),
                    radius = size.maxDimension * 0.48f,
                    center = Offset(size.width * 0.5f, 0f)
                )
            }
    ) {
        CompositionLocalProvider(LocalContentColor provides onBg) {
            content()
        }
    }
}

@Composable
fun DreamCityLogoBadge(
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF0F1D17))
            .border(2.dp, primary, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_dream_city),
            contentDescription = stringResource(id = R.string.logo_content_desc),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

fun categoryFoodDrawableRes(category: String): Int = when {
    category.contains("يمنية") -> R.drawable.img_yemeni_hero_feast
    category.contains("بحري") || category.contains("سمك") -> R.drawable.img_yemeni_seafood
    category.contains("مشروب") || category.contains("عصير") -> R.drawable.img_yemeni_drinks
    category.contains("حلوي") || category.contains("مثلج") -> R.drawable.img_yemeni_kunafa
    category.contains("فتة") || category.contains("مخبوز") -> R.drawable.img_yemeni_fattah
    category.contains("فطور") || category.contains("فول") -> R.drawable.img_dish_foul_yemeni
    category.contains("سلط") -> R.drawable.img_dish_salad
    category.contains("مقبلات") -> R.drawable.img_dish_hummus_mutabbal
    category.contains("أرز") || category.contains("رز") -> R.drawable.img_yemeni_biryani
    category.contains("عربية") || category.contains("شورب") -> R.drawable.img_yemeni_stew
    category.contains("شاورما") || category.contains("بروست") -> R.drawable.img_yemeni_broast
    category.contains("بيتزا") || category.contains("برجر") || category.contains("سندوتش") -> R.drawable.img_yemeni_pizza_burger
    category.contains("لحوم") || category.contains("مشوي") || category.contains("دجاج") -> R.drawable.img_yemeni_grills
    else -> R.drawable.img_yemeni_mandi
}

fun dishFoodDrawableRes(dishName: String, category: String): Int {
    val n = dishName.lowercase()
    return when {
        // Adeni tea & Yemeni qishr coffee — distinct from generic tea/coffee
        n.contains("شاي عدني") || n.contains("قهوة قشر") ->
            R.drawable.img_dish_adeni_tea

        // Hot drinks (tea & coffee) — distinct from juices & cola
        n.contains("شاي") || n.contains("قهوة") || n.contains("بُن") ||
            n.contains("نسكافي") -> R.drawable.img_dish_tea_coffee

        // Soft drinks & water
        n.contains("كوكاكولا") || n.contains("بيبسي") || n.contains("ماء") ->
            R.drawable.img_dish_cola_water

        // Ice cream (saj, rolled, cups) — checked BEFORE cocktails/juice
        n.contains("أيسكريم") || n.contains("ايسكريم") || n.contains("صاج ") ->
            R.drawable.img_dish_icecream

        // Signature Yemeni Arayesi & Cocktail juices
        n.contains("عرائسي") && (n.contains("عصير") || category.contains("مشروب")) ||
            n.contains("فخفخينة") || n.contains("كوكتيل دريم") || n.contains("طبقات دريم") ->
            R.drawable.img_dish_arayes_juice

        // Fruit salad & fruit platter
        (n.contains("فواكة") || n.contains("فواكه")) && !n.contains("عصير") ->
            R.drawable.img_dish_fruit_salad

        // Mango & golden tropical juices
        n.contains("مانجو") || n.contains("عمباء") || n.contains("أناناس") || n.contains("شمام") ->
            R.drawable.img_dish_mango_juice

        // Fresh juices
        n.contains("عصير") || n.contains("ليمون") ||
            n.contains("برتقال") || (n.contains("فراولة") && category.contains("مشروب")) ||
            n.contains("أفوكادو") || n.contains("جوافة") || n.contains("رمان") ||
            n.contains("كيوي") || n.contains("تفاح") ||
            n.contains("عنب") || n.contains("زنجبيل") ->
            R.drawable.img_dish_fresh_juices

        // Kunafa
        n.contains("كنافة") || n.contains("عش البلبل") ->
            R.drawable.img_yemeni_kunafa

        // Basbousa, Balah El Sham, Znoude El Sit
        n.contains("بسبوسة") || n.contains("بلح الشام") || n.contains("طرمبه") ||
            n.contains("زنود الست") ->
            R.drawable.img_dish_basbousa

        // Baklava, Maamoul, Petit-four, Ghraybeh, Sable, Mawalih
        n.contains("بقلاوة") || n.contains("معمول") || n.contains("سابله") ||
            n.contains("بيتفور") || n.contains("غريبات") || n.contains("موالح") ->
            R.drawable.img_dish_baklava

        // Cakes, Cheesecake, Torte, Gateau, Brownies, Swiss Roll, Mousse, Trelice
        n.contains("ترته") || n.contains("تورتة") || n.contains("جاتو") ||
            n.contains("كيك") || n.contains("تشيز") || n.contains("موس") ||
            n.contains("سويس") || n.contains("براونيز") || n.contains("تريجليه") ||
            n.contains("بلاك فورست") || n.contains("وايت فورست") ->
            R.drawable.img_dish_cake

        // Pizza
        n.contains("بيتزا") ->
            R.drawable.img_dish_pizza

        // Burger & hot sandwiches (Zinger, Fajita)
        n.contains("برجر") || n.contains("زنجر") || n.contains("فاهيتا") ->
            R.drawable.img_dish_burger

        // Shawarma (wraps & plates)
        n.contains("شاورما") ->
            R.drawable.img_dish_shawarma

        // Broast & fries
        n.contains("بروست") || n.contains("شيبس") ->
            R.drawable.img_yemeni_broast

        // Shrimp
        n.contains("جمبري") ->
            R.drawable.img_dish_shrimp

        // Adeni Sayadiah fish & rice
        n.contains("صيادية") ->
            R.drawable.img_dish_fish_sayadiah

        // Fish & Seafood
        n.contains("سمك") || n.contains("لخم") ||
            n.contains("لُخم") || n.contains("لٌخم") || n.contains("بنجيز") ||
            n.contains("ديرك") || n.contains("اسكالوب") || n.contains("بحري") ->
            R.drawable.img_yemeni_seafood

        // Grape leaves (warak enab)
        n.contains("ورق عنب") ->
            R.drawable.img_dish_grape_leaves

        // Shafout & Sahawiq
        n.contains("شفوت") || n.contains("سحاوق") ->
            R.drawable.img_dish_shafout

        // Salads
        n.contains("سلطة") || n.contains("سلط") || n.contains("فتوش") ||
            n.contains("تبولة") ->
            R.drawable.img_dish_salad

        // Hummus, Mutabbal & Baba Ghanoush mezze
        n.contains("حمص") || n.contains("حُمص") || n.contains("متبل") ||
            n.contains("بابا غنوج") ->
            R.drawable.img_dish_hummus_mutabbal

        // Pickles, Olives, Dips
        n.contains("مخلل") || n.contains("زيتون") ||
            n.contains("زبادي") || n.contains("ثوم") || n.contains("صوص") ||
            n.contains("جبن أبو ولد") ->
            R.drawable.img_yemeni_appetizers

        // Traditional Malawah & Flatbreads
        n.contains("ملوح") || n.contains("رغيف") || n.contains("دبل كرس") ->
            R.drawable.img_dish_malawah

        // Royal Maasoub & Areekah — distinct from sweet Fattah
        n.contains("معصوب") || n.contains("عريكة") || n.contains("عريكه") ->
            R.drawable.img_dish_maasoub_areekah

        // Sweet Fattah
        n.contains("فتة") || n.contains("فته") ->
            R.drawable.img_yemeni_fattah

        // Eggs & Tuna Qallaba
        n.contains("بيض") || (n.contains("تونة") && !n.contains("بيتزا") && !n.contains("سلط")) ->
            R.drawable.img_dish_eggs

        // Yemeni Foul mudammas — distinct from Fasoulia & Peas
        n.contains("فول") ->
            R.drawable.img_dish_foul_yemeni

        // Fasoulia & Peas
        n.contains("فاصوليا") || n.contains("بازيليا") ->
            R.drawable.img_yemeni_breakfast

        // Liver (Kebdah)
        n.contains("كبده") || n.contains("كبدة") ->
            R.drawable.img_dish_liver

        // Soup
        n.contains("شربة") || n.contains("شوربة") ->
            R.drawable.img_dish_soup

        // Baked Pasta / Macaroni Bechamel / Vermicelli
        n.contains("معكرونة") || n.contains("باشاميل") || n.contains("شعيرية") ->
            R.drawable.img_dish_pasta

        // Yemeni specialties: Bint Al Sahn, Mutabbaq, Aseed, Shaoubia, Marsa, Maqshoush
        n.contains("بنت الصحن") ->
            R.drawable.img_dish_bint_alsahn
        n.contains("مطبق") ->
            R.drawable.img_dish_mutabbaq
        n.contains("شعوبية") || n.contains("مرسة") || n.contains("مقشوش") ||
            n.contains("رطب بالملوح") || n.contains("فطير يمني") ->
            R.drawable.img_yemeni_fattah
        n.contains("كبان") ->
            R.drawable.img_dish_malawah
        n.contains("عصيد") || n.contains("هريس") ->
            R.drawable.img_yemeni_stew

        // Araisi meat / marina bread grills (non-juice)
        n.contains("مارينا") || n.contains("عرائسي") ->
            R.drawable.img_dish_araisi_marina

        // Oqdah (chicken vs meat clay pot) — checked BEFORE Saltah
        (n.contains("عقدة") || n.contains("عقده")) && n.contains("دجاج") ->
            R.drawable.img_dish_oqdah_chicken
        n.contains("عقدة") || n.contains("عقده") || n.contains("دقة") || n.contains("دقه") ||
            n.contains("نفر ماكس") ->
            R.drawable.img_dish_oqdah_meat

        // Fahsa in stone maghsh — distinct from Saltah
        n.contains("فحسة") || n.contains("فحسه") ->
            R.drawable.img_dish_fahsah_clay

        // Saltah, Qallaba, Tafayah
        n.contains("سلتة") || n.contains("سلته") ||
            n.contains("طفاية") || n.contains("قلابة") ->
            R.drawable.img_yemeni_saltah

        // Traditional Stews
        n.contains("برمة") || n.contains("برمه") || n.contains("ملوخية") || n.contains("بامية") ||
            n.contains("محشي") || n.contains("مسقع") || n.contains("مشكل فرم") ||
            n.contains("مشكل عادي") || n.contains("هوري") || n.contains("مجموع") ->
            R.drawable.img_yemeni_stew

        // Adeni Zurbian
        n.contains("زربيان") ->
            R.drawable.img_dish_zurbian_adeni

        // Festive Quarter Lamb & Lamb Head Feast
        n.contains("ذبيحة") || n.contains("رأس غنم") ->
            R.drawable.img_dish_lamb_feast

        // Haneeth
        n.contains("حنيذ") ->
            R.drawable.img_dish_haneeth_lamb

        // Madfoon
        n.contains("مدفون") ->
            R.drawable.img_dish_madfoon_meat

        // Madghout (meat vs chicken)
        n.contains("مضغوط") && n.contains("لحم") ->
            R.drawable.img_dish_zurbian_adeni
        n.contains("مضغوط") ->
            R.drawable.img_dish_madghout_chicken

        // Mandi
        n.contains("مندي") ->
            R.drawable.img_yemeni_mandi

        // Biryani, Saleeq, Peshawari
        n.contains("برياني") || n.contains("بشاور") || n.contains("سليق") ->
            R.drawable.img_yemeni_biryani

        // Madhbi on volcanic stones — distinct from mixed grills
        n.contains("مضبي") || n.contains("مظبي") ->
            R.drawable.img_dish_madhbi_stone

        // Shish Tawook & Chicken Kebab Skewers
        n.contains("شيش") || n.contains("كباب دجاج") ->
            R.drawable.img_dish_shish_tawook

        // Meat Kebab Skewers (Baladi, Khashkhash, Hindi)
        n.contains("كباب") ->
            R.drawable.img_dish_kebab_skewers

        // Awsal Meat Cubes, Mazmoum, Lahm Sighar
        n.contains("أوصال") || n.contains("مزموم") || n.contains("لحم صغار") ->
            R.drawable.img_dish_awsal_meat

        // Golden Rotisserie Chicken (Shawaya / Maslouq)
        n.contains("شواية") || n.contains("مسلوق") || n.contains("مسحب") ->
            R.drawable.img_dish_shawaya_rotisserie

        // Charcoal Chicken / Farooj / Daffah
        n.contains("فحم") || n.contains("فروج") || n.contains("دفة") ->
            R.drawable.img_dish_charcoal_chicken

        // Mixed Grills & Mabshoor
        n.contains("مشاوي") || n.contains("مبشور") ->
            R.drawable.img_yemeni_grills

        else -> categoryFoodDrawableRes(category)
    }
}

private fun dishSubtitleHint(dishName: String, category: String): String {
    val n = dishName.lowercase()
    return when {
        n.contains("مندي") -> "أرز بسمتي مبهر على نار هادئة مع الدقوس"
        n.contains("حنيذ") -> "متبل بالمرخ والتوابل اليمنية الأصيلة"
        n.contains("مدفون") -> "مطبوخ بالتوابل والزعفران مع أرز فاخر"
        n.contains("مضغوط") -> "أرز مضغوط بالبهارات اليمنية والدقوس الحار"
        n.contains("زربيان") -> "نكهة عدنية أصيلة بالزعفران والبطاطس"
        n.contains("برياني") -> "أرز هندي معطر بالهيل والبصل المقرمش"
        n.contains("عقدة") -> "في المغش الحجري مع الخضار والملوح الساخن"
        n.contains("سلتة") || n.contains("فحسة") -> "حار على الجمر مع الحلبة والملوح الطازج"
        n.contains("كبده") || n.contains("كبدة") -> "طازجة مقلقلة على الصاج بالبهارات والكمون"
        n.contains("كباب") -> "أسياخ طازجة مشوية على الفحم مع الثوم"
        n.contains("شيش") -> "دجاج متبل بالزبادي والبابريكا على الفحم"
        n.contains("أوصال") -> "مكعبات لحم بلدي متبلة ومشوية على الجمر"
        n.contains("مارينا") || n.contains("عرائسي") -> "لحم متبل محشو بخبز محمص على الفحم"
        n.contains("مشاوي") || n.contains("مبشور") -> "تشكيلة فاخرة من مشاوي دريم سيتي"
        n.contains("فحم") || n.contains("فروج") || n.contains("شواية") -> "دجاج ذهبي مقرمش بتتبيلة الفحم الخاصة"
        n.contains("دفة") || n.contains("لحم صغار") || n.contains("مزموم") -> "محضر طازجاً بالبهارات اليمنية الأصيلة"
        n.contains("ذبيحة") || n.contains("رأس غنم") -> "مناسب للولائم والمناسبات العائلية"
        n.contains("برمة") -> "مرق يمني أصيل بالخضار والتوابل الدافئة"
        n.contains("بنت الصحن") -> "رقائق مورقة بالسمن البلدي والعسل الطبيعي"
        n.contains("مطبق") -> "محضّر طازجاً على الصاج بحشوة غنية"
        n.contains("شاي عدني") -> "محضّر بالحليب والهيل على الطريقة العدنية"
        n.contains("قهوة قشر") -> "مشروب يمني دافئ بالزنجبيل والقرفة"
        n.contains("بيتزا") -> "عجينة طرية بصلصة الطماطم وجبنة الموزاريلا"
        n.contains("برجر") || n.contains("زنجر") -> "تقدم ساخنة مع الصوص الخاص والخضار"
        n.contains("شاورما") -> "متبلة بالبهارات العربية مع صوص الثوم"
        n.contains("بروست") -> "دجاج مقرمش يقدم مع البطاطس والثوم"
        n.contains("سمك") || n.contains("صيادية") || n.contains("جمبري") -> "مأكولات بحرية طازجة يومياً بتتبيلة خاصة"
        n.contains("عصير") || n.contains("كوكتيل") -> "محضر طازجاً من أجود الفواكه الطبيعية"
        n.contains("كنافة") || n.contains("بقلاوة") || n.contains("بسبوسة") -> "حلوى شرقية طازجة محضرة يومياً"
        n.contains("كيك") || n.contains("تشيز") || n.contains("ترته") -> "حلوى فاخرة بنكهة غنية وتقديم مميز"
        n.contains("سلط") || n.contains("تبولة") || n.contains("فتوش") -> "خضار طازجة يومياً مع التتبيلة الخاصة"
        category.contains("يمنية") -> "طبق يمني أصيل من مطبخ دريم سيتي"
        else -> "محضّر طازجاً يومياً بأجود المكونات"
    }
}

private fun dishPrepTimeLabel(dishName: String, category: String): String {
    val n = dishName.lowercase()
    return when {
        n.contains("ذبيحة") || n.contains("رأس غنم") -> "35–45 د"
        category.contains("مشروب") || category.contains("عصير") || n.contains("ماء") -> "5–8 د"
        category.contains("سلط") || category.contains("مقبلات") -> "8–12 د"
        category.contains("حلوي") || n.contains("كيك") -> "10–15 د"
        n.contains("شاورما") || n.contains("برجر") || n.contains("زنجر") -> "12–18 د"
        n.contains("بيتزا") || n.contains("بروست") -> "18–25 د"
        n.contains("مشاوي") || n.contains("كباب") || n.contains("أوصال") || n.contains("شيش") -> "20–28 د"
        else -> "15–22 د"
    }
}

private fun dishServingLabel(dishName: String, category: String): String {
    val n = dishName.lowercase()
    return when {
        n.contains("ذبيحة") || n.contains("عائلي") || n.contains("مشكل") -> "عائلي / مشاركة"
        n.contains("نفر") || n.contains("حبة") -> "وجبة مشبعة"
        n.contains("نص") || n.contains("نصف") -> "يكفي 1–2"
        category.contains("مشروب") || category.contains("عصير") -> "بارد ومنعش"
        n.contains("شاي") || n.contains("قهوة") -> "ساخن وطازج"
        category.contains("حلوي") -> "حلوى طازجة"
        else -> "طبق فردي"
    }
}

private fun dishRatingText(item: MenuItemEntity): String =
    when {
        item.isPopular || item.tags.contains("مميز") -> "4.9"
        item.id % 3 == 0 -> "4.8"
        else -> "4.7"
    }

private fun isSavoryDish(category: String, name: String): Boolean {
    val combined = "$category $name".lowercase()
    return !(combined.contains("مشروب") || combined.contains("عصير") || combined.contains("شاي") ||
        combined.contains("قهوة") || combined.contains("حلوي") || combined.contains("كيك") ||
        combined.contains("كنافة") || combined.contains("بقلاوة") || combined.contains("بسبوسة") ||
        combined.contains("ايسكريم") || combined.contains("أيسكريم") || combined.contains("ماء"))
}

@Composable
fun DishImage(
    imagePath: String,
    category: String,
    contentDescription: String,
    iconSize: Dp = 40.dp,
    dishName: String = contentDescription,
    modifier: Modifier = Modifier
) {
    val visual = remember(category) { DreamCityCatalog.visualFor(category) }
    val drawableRes = remember(dishName, category) { dishFoodDrawableRes(dishName, category) }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = imagePath) {
        value = if (imagePath.isNotBlank()) {
            withContext(Dispatchers.IO) { ImageStorage.loadImageBitmap(imagePath) }
        } else null
    }
    Box(
        modifier = modifier.background(Brush.linearGradient(listOf(visual.startColor, visual.endColor))),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun SplashScreenOverlay(
    restaurantName: String,
    tagline: String,
    visible: Boolean,
    isStaffMode: Boolean = false,
    onDismiss: () -> Unit
) {
    val scale = remember { Animatable(0.55f) }
    val alpha = remember { Animatable(0f) }
    val infinite = rememberInfiniteTransition(label = "welcome_aura")
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val orbit by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "orbit"
    )

    LaunchedEffect(visible) {
        if (visible) {
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
            alpha.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
            delay(if (isStaffMode) 1500 else 2000)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(450))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (isStaffMode) listOf(Color(0xFF1D1813), Color(0xFF13100D), Color(0xFF0C0A08))
                        else listOf(Color(0xFF231B13), Color(0xFF13100D), Color(0xFF0C0A08))
                    )
                )
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            // Pulsing golden halo rings + orbiting sparkles
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.41f)
                val baseR = size.minDimension * 0.28f
                drawCircle(
                    color = Color(0xFFF5B041).copy(alpha = 0.12f),
                    radius = baseR * pulse * 1.25f,
                    center = center
                )
                drawCircle(
                    color = Color(0xFFFDE68A).copy(alpha = 0.30f),
                    radius = baseR * pulse,
                    center = center,
                    style = Stroke(width = 3f)
                )
                drawCircle(
                    color = Color(0xFFF5B041).copy(alpha = 0.18f),
                    radius = baseR * 1.48f,
                    center = center,
                    style = Stroke(width = 2f)
                )
                for (i in 0 until 8) {
                    val angle = orbit + i * (Math.PI / 4.0).toFloat()
                    val dist = baseR * (1.22f + (i % 2) * 0.22f)
                    val px = center.x + cos(angle) * dist
                    val py = center.y + sin(angle) * dist
                    drawCircle(
                        color = Color(0xFFFDE68A).copy(alpha = if (i % 2 == 0) 0.78f else 0.35f),
                        radius = if (i % 2 == 0) 6f else 4f,
                        center = Offset(px, py)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(28.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(196.dp)
                        .scale(scale.value)
                        .clip(CircleShape)
                        .background(Color(0xFF0F1D17))
                        .border(3.dp, Color(0xFFF5B041), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_dream_city),
                        contentDescription = stringResource(id = R.string.logo_content_desc),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = if (isStaffMode) "بوابة إدارة $restaurantName" else "أهلاً وسهلاً بكم في",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color(0xFFFAF6F0).copy(alpha = 0.94f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.alpha(alpha.value)
                )
                if (!isStaffMode) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = restaurantName,
                        style = MaterialTheme.typography.displayLarge,
                        color = Color(0xFFF5B041),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.alpha(alpha.value)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isStaffMode) "لوحة المحاسب • السائق • المطبخ • الإدارة" else tagline.ifBlank { "طعم أصيل .. جودة عالية" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFB3A798),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.alpha(alpha.value)
                )
                Spacer(modifier = Modifier.height(34.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF5B041),
                        contentColor = Color(0xFF1B1204)
                    ),
                    contentPadding = PaddingValues(horizontal = 36.dp, vertical = 14.dp),
                    modifier = Modifier
                        .alpha(alpha.value)
                        .heightIn(min = 54.dp)
                        .testTag("welcome_enter_button")
                ) {
                    Text(
                        text = if (isStaffMode) "الدخول إلى لوحة الإدارة" else "ادخل إلى المنيو",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (actionText != null && onActionClick != null) {
            Surface(
                onClick = onActionClick,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = actionText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryCard(
    categoryName: String,
    itemCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drawableRes = remember(categoryName) { categoryFoodDrawableRes(categoryName) }
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.12f)
            .testTag("category_card_$categoryName")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = categoryName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.42f to Color.Transparent,
                            0.74f to Color(0x9E0E0E11),
                            1.0f to Color(0xEB0E0E11)
                        )
                    )
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 11.dp)
            ) {
                Text(
                    text = categoryName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "$itemCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DishCard(
    item: MenuItemEntity,
    onClick: () -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dish_card_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            ) {
                DishImage(
                    imagePath = item.imageUri,
                    category = item.category,
                    contentDescription = item.name,
                    dishName = item.name,
                    iconSize = 38.dp,
                    modifier = Modifier.fillMaxSize()
                )
                if (!item.isAvailable) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(color = StatusDanger, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                text = "غير متوفر",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                } else if (item.isPopular || item.tags.contains("مميز")) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "مميز",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                if (item.isAvailable) {
                    val prepTime = remember(item.name, item.category) { dishPrepTimeLabel(item.name, item.category) }
                    Surface(
                        color = Color(0xBD0E0E11),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = Color(0xFFF3D590),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = prepTime,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
            val subtitleText = remember(item.description, item.name, item.category) {
                item.description.ifBlank { dishSubtitleHint(item.name, item.category) }
            }
            val ratingText = remember(item.id, item.isPopular, item.tagsCsv) { dishRatingText(item) }
            Column(modifier = Modifier.padding(start = 11.dp, end = 4.dp, top = 9.dp, bottom = 5.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 7.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(end = 7.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = FormatAndJson.formatPriceYr(item.price),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = ratingText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onAddClick,
                        enabled = item.isAvailable,
                        modifier = Modifier.testTag("add_dish_${item.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (item.isAvailable) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "إضافة ${item.name}",
                                tint = if (item.isAvailable) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusPill(stage: OrderStage, modifier: Modifier = Modifier) {
    val bg = when (stage) {
        OrderStage.NEW -> StatusDanger
        OrderStage.RECEIVED -> BrandOrange
        OrderStage.PREPARING -> StatusWarning
        OrderStage.READY -> Color(0xFF66BB6A)
        OrderStage.OUT -> StatusInfo
        OrderStage.CLOSED -> StatusSuccess
    }
    Surface(
        color = bg.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, bg.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Text(
            text = stage.labelAr,
            style = MaterialTheme.typography.labelMedium,
            color = bg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            shape = CircleShape,
            modifier = Modifier.size(80.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun DreamCityBottomBar(
    currentTab: CustomerTab,
    cartCount: Int,
    onSelectTab: (CustomerTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(MaterialTheme.colorScheme.outline)
            )
            NavigationBar(
                containerColor = Color.Transparent,
                tonalElevation = 0.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                val items = listOf(
                    Triple(CustomerTab.HOME, "الرئيسية", Icons.Rounded.Home),
                    Triple(CustomerTab.CATEGORIES, "الأقسام", Icons.Rounded.GridView),
                    Triple(CustomerTab.SMART_PICKER, "اختار لي", Icons.Rounded.AutoAwesome),
                    Triple(CustomerTab.CART, "السلة", Icons.Rounded.ShoppingCart),
                    Triple(CustomerTab.ORDERS, "طلباتي", Icons.Rounded.Inventory2)
                )
                items.forEach { (tab, label, icon) ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        icon = {
                            if (tab == CustomerTab.CART && cartCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ) {
                                            Text(if (cartCount > 99) "99+" else "$cartCount")
                                        }
                                    }
                                ) {
                                    Icon(imageVector = icon, contentDescription = label)
                                }
                            } else {
                                Icon(imageVector = icon, contentDescription = label)
                            }
                        },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DishDetailDialog(
    item: MenuItemEntity,
    suggestedDrink: MenuItemEntity?,
    onDismiss: () -> Unit,
    onAddDish: (MenuItemEntity) -> Unit,
    onAddDishWithQty: ((MenuItemEntity, Int) -> Unit)? = null
) {
    var quantity by remember(item.id) { mutableIntStateOf(1) }
    val showSavoryPrefs = remember(item.category, item.name) { isSavoryDish(item.category, item.name) }
    val prepTime = remember(item.name, item.category) { dishPrepTimeLabel(item.name, item.category) }
    val servingLabel = remember(item.name, item.category) { dishServingLabel(item.name, item.category) }
    val ratingText = remember(item.id, item.isPopular, item.tagsCsv) { dishRatingText(item) }
    val fullDescription = remember(item.description, item.name, item.category) {
        item.description.ifBlank { dishSubtitleHint(item.name, item.category) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(228.dp)
                ) {
                    DishImage(
                        imagePath = item.imageUri,
                        category = item.category,
                        contentDescription = item.name,
                        dishName = item.name,
                        iconSize = 72.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.58f to Color.Transparent,
                                    1.0f to Color(0xCC0E0E11)
                                )
                            )
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .testTag("close_dish_dialog")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xC70E0E11)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = Color.White)
                        }
                    }
                    Surface(
                        color = Color(0xCC0E0E11),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = item.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (!item.isAvailable) {
                        Surface(
                            color = StatusDanger,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "غير متوفر حالياً",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = FormatAndJson.formatPriceYr(item.price),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 3-item detail metadata strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$ratingText تقييم",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = prepTime,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restaurant,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = servingLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = fullDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "يُحضّر طازجاً عند تأكيد الطلب ويُقدّم بأفضل جودة ونكهة من مطبخ دريم سيتي.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                    )

                    if (item.tags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item.tags.forEach { tag ->
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showSavoryPrefs) {
                        Spacer(modifier = Modifier.height(14.dp))
                        val sidesNote = remember(item.name, item.category) {
                            val n = item.name.lowercase()
                            when {
                                n.contains("مندي") || n.contains("حنيذ") || n.contains("مدفون") ||
                                    n.contains("مضغوط") || n.contains("زربيان") || n.contains("برياني") ->
                                    listOf("دقوس حار طازج", "سحاوق بالجبن", "سلطة خضراء", "مرق ساخن")
                                n.contains("كباب") || n.contains("مشاوي") || n.contains("أوصال") ||
                                    n.contains("شيش") || n.contains("مظبي") || n.contains("مضبي") ->
                                    listOf("ثومية كريمية", "خبز ساخن", "بطاطس مقلية", "مخلل مشكل")
                                n.contains("سلتة") || n.contains("فحسة") || n.contains("عقدة") || n.contains("فول") ->
                                    listOf("ملوح طازج", "حلبة مخفوقة", "ليمون طازج", "سحاوق أخضر")
                                n.contains("سمك") || n.contains("جمبري") || n.contains("صيادية") ->
                                    listOf("صلصة طحينة", "ليمون طازج", "سلطة خضراء", "أرز صيادية")
                                else -> listOf("تحضير طازج", "تغليف حراري", "جودة عالية")
                            }
                        }
                        Text(
                            text = "المرافقات والمميزات المقترحة",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            sidesNote.forEach { side ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "✓ $side",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (suggestedDrink != null && suggestedDrink.id != item.id) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    DishImage(
                                        imagePath = suggestedDrink.imageUri,
                                        category = suggestedDrink.category,
                                        contentDescription = suggestedDrink.name,
                                        dishName = suggestedDrink.name,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "يتنسّق مع: ${suggestedDrink.name}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = FormatAndJson.formatPriceYr(suggestedDrink.price),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onAddDish(suggestedDrink) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("أضفه")
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Quantity Stepper
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = { if (quantity > 1) quantity-- },
                                    enabled = quantity > 1 && item.isAvailable,
                                    modifier = Modifier.testTag("dialog_qty_minus")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "إنقاص الكمية",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "$quantity",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                IconButton(
                                    onClick = { if (quantity < 20) quantity++ },
                                    enabled = item.isAvailable,
                                    modifier = Modifier.testTag("dialog_qty_plus")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "زيادة الكمية",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (onAddDishWithQty != null) {
                                    onAddDishWithQty(item, quantity)
                                } else {
                                    repeat(quantity) { onAddDish(item) }
                                }
                                onDismiss()
                            },
                            enabled = item.isAvailable,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("dialog_add_to_cart")
                        ) {
                            Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (item.isAvailable) "أضف • ${FormatAndJson.formatPriceYr(item.price * quantity)}"
                                else "غير متوفر",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TableChatDialog(
    messages: List<KitchenMessageEntity>,
    onSend: (table: String, text: String) -> Unit,
    onDismiss: () -> Unit
) {
    var tableNumber by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    val filtered = remember(messages, tableNumber) {
        if (tableNumber.isBlank()) messages.take(15)
        else messages.filter { it.tableNumber == tableNumber.trim() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
                .heightIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "راسل الكاشير من طاولتك",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = tableNumber,
                    onValueChange = { tableNumber = it },
                    label = { Text("رقم الطاولة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text("مثال: ممكن ماء إضافي؟") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (tableNumber.isNotBlank() && text.isNotBlank()) {
                                onSend(tableNumber, text)
                                text = ""
                            }
                        },
                        enabled = tableNumber.isNotBlank() && text.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 52.dp)
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = "إرسال")
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                if (filtered.isEmpty()) {
                    Text(
                        text = "لا توجد رسائل بعد. اكتب رقم طاولتك وأرسل طلبك للكاشير.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        items(filtered, key = { it.id }) { msg ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "طاولة ${msg.tableNumber}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = FormatAndJson.formatTime(msg.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    if (msg.reply.isNotBlank()) {
                                        Surface(
                                            color = StatusSuccess.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "رد ${msg.repliedBy.ifBlank { "الكاشير" }}: ${msg.reply}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StatusSuccess,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "بانتظار رد الكاشير…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
