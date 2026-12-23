package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.SmartMealResult
import com.example.ui.components.SectionHeader
import com.example.ui.theme.StatusSuccess
import com.example.util.FormatAndJson

@Composable
fun SmartPickerScreen(
    result: SmartMealResult?,
    onMoodClick: (String) -> Unit,
    onBuildMeal: (budget: Int, people: Int, pref: String) -> Unit,
    onAddComboToCart: (List<Pair<Int, Int>>) -> Unit
) {
    val moods = listOf("خفيف", "شبعان", "حلو", "للعائلة", "للأطفال")
    val preferences = listOf(
        "any" to "بدون تفضيل",
        "meat" to "لحوم ومشويات",
        "pizza" to "بيتزا وبرجر",
        "rice" to "أرز وأطباق عربية"
    )
    var selectedMood by remember { mutableStateOf<String?>(null) }
    var budgetText by remember { mutableStateOf("") }
    var peopleText by remember { mutableStateOf("2") }
    var selectedPref by remember { mutableStateOf("any") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF3E2208), Color(0xFF18110A))))
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color(0xFFFFA500).copy(alpha = 0.2f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFFFFC04D),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "الكاشير الذكي",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color(0xFFFFC04D)
                        )
                        Text(
                            text = "نقترح لك وجبة متوازنة من المنيو حسب مزاجك أو ميزانيتك",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE7D8C3)
                        )
                    }
                }
            }
        }

        // Mood Quick Suggestions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "اختار حسب مزاجك")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(moods) { mood ->
                        FilterChip(
                            selected = selectedMood == mood,
                            onClick = {
                                selectedMood = mood
                                onMoodClick(mood)
                            },
                            label = { Text(mood, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mood_chip_$mood")
                        )
                    }
                }
            }
        }

        // Budget Meal Builder
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(title = "اقتراح حسب الميزانية والعدد")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = budgetText,
                            onValueChange = { budgetText = FormatAndJson.normalizeDigits(it).filter(Char::isDigit) },
                            label = { Text("الميزانية (YR)") },
                            placeholder = { Text("مثال: 5000") },
                            leadingIcon = { Icon(Icons.Rounded.Wallet, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("smart_budget_input")
                        )
                        OutlinedTextField(
                            value = peopleText,
                            onValueChange = { peopleText = FormatAndJson.normalizeDigits(it).filter(Char::isDigit) },
                            label = { Text("عدد الأشخاص") },
                            leadingIcon = { Icon(Icons.Rounded.People, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("smart_people_input")
                        )
                    }

                    Text(
                        text = "نوع الوجبة المفضلة",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(preferences) { (key, label) ->
                            FilterChip(
                                selected = selectedPref == key,
                                onClick = { selectedPref = key },
                                label = { Text(label) },
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            selectedMood = null
                            val budget = budgetText.toIntOrNull() ?: 0
                            val people = (peopleText.toIntOrNull() ?: 2).coerceAtLeast(1)
                            onBuildMeal(budget, people, selectedPref)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("smart_suggest_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("اقترح لي وجبة الآن", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Result Card
        if (result != null) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = result.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = {
                                    if (selectedMood != null) {
                                        onMoodClick(selectedMood!!)
                                    } else {
                                        onBuildMeal(
                                            budgetText.toIntOrNull() ?: 0,
                                            (peopleText.toIntOrNull() ?: 2).coerceAtLeast(1),
                                            selectedPref
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "اقتراح آخر", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("بدّل")
                            }
                        }

                        if (result.errorMessage != null) {
                            Text(
                                text = result.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            result.lines.forEach { line ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (line.quantity > 1) "• ${line.name} × ${line.quantity}" else "• ${line.name}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = FormatAndJson.formatPriceYr(line.lineTotal),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("المجموع", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = FormatAndJson.formatPriceYr(result.totalPrice),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (result.remainingBudget != null) {
                                Text(
                                    text = "المتبقي من ميزانيتك: ${FormatAndJson.formatPriceYr(result.remainingBudget)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StatusSuccess
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    onAddComboToCart(result.lines.map { it.menuItemId to it.quantity })
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("add_smart_combo_button")
                            ) {
                                Icon(Icons.Rounded.ShoppingCart, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("أضف الاقتراح بالكامل للسلة")
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
