package com.example.domain

import com.example.data.local.MenuItemEntity
import com.example.data.model.SmartComboLine
import com.example.data.model.SmartMealResult

object SmartCashierEngine {
    private val MEAT_CATS = setOf("لحوم ودجاج ومشويات", "شاورما وبروست", "بحريات", "أطباق عربية وشوربات")
    private val PIZZA_CATS = setOf("بيتزا وبرجر وسندوتشات")
    private val RICE_CATS = setOf("أرز")
    private val SWEET_CATS = setOf("حلويات ومثلجات")
    private val SALAD_CATS = setOf("سلطات", "مقبلات")

    private fun kindOf(item: MenuItemEntity): String = when {
        item.category in SWEET_CATS -> "sweet"
        item.category in PIZZA_CATS -> "pizza"
        item.category in RICE_CATS -> "rice"
        item.category in SALAD_CATS -> "salad"
        else -> "meat"
    }

    fun drinkFor(item: MenuItemEntity, allItems: List<MenuItemEntity>): MenuItemEntity? {
        val drinks = allItems.filter { it.category == "مشروبات" }
        if (drinks.isEmpty()) return null
        val prefs = when (kindOf(item)) {
            "pizza" -> listOf("كوكا", "عصير", "ماء")
            "sweet" -> listOf("قهوة", "شاي", "عصير")
            "salad" -> listOf("عصير", "ماء")
            else -> listOf("عصير", "ماء", "كوكا", "شاي")
        }
        val good = drinks.filter { d -> prefs.any { d.name.contains(it) } }
        return (good.ifEmpty { drinks }).randomOrNull()
    }

    fun buildCombo(mood: String, allItems: List<MenuItemEntity>): SmartMealResult {
        if (allItems.isEmpty()) {
            return SmartMealResult("اقتراح لمزاج \"$mood\"", emptyList(), 0, null, "المنيو فارغ حالياً")
        }
        val mains = allItems.filter {
            it.category in MEAT_CATS || it.category in PIZZA_CATS || it.category in RICE_CATS || it.category == "فطور وفول"
        }
        val salads = allItems.filter { it.category in SALAD_CATS }
        val sweets = allItems.filter { it.category in SWEET_CATS }
        val kidsPool = allItems.filter { it.category in PIZZA_CATS || it.category == "شاورما وبروست" }

        val main = when (mood) {
            "خفيف" -> (salads.ifEmpty { allItems }).randomOrNull()
            "حلو" -> (sweets.ifEmpty { allItems }).randomOrNull()
            "للأطفال" -> (kidsPool.ifEmpty { allItems }).randomOrNull()
            else -> (mains.ifEmpty { allItems }).randomOrNull()
        } ?: return SmartMealResult("اقتراح لمزاج \"$mood\"", emptyList(), 0, null, "لا يوجد اقتراح حالياً")

        val chosen = mutableListOf(main)
        if (mood == "للعائلة") {
            allItems.filter { it.category in RICE_CATS }.randomOrNull()?.let { chosen.add(it) }
            salads.randomOrNull()?.let { chosen.add(it) }
        }
        if (mood != "خفيف") {
            drinkFor(main, allItems)?.let { chosen.add(it) }
        }
        val lines = chosen.map { SmartComboLine(it.id, it.name, it.price, 1) }
        return SmartMealResult(
            title = "وجبة مقترحة لمزاج \"$mood\"",
            lines = lines,
            totalPrice = lines.sumOf { it.lineTotal },
            remainingBudget = null
        )
    }

    fun buildMeal(
        budget: Int,
        peopleCount: Int,
        preference: String, // "any", "meat", "pizza", "rice"
        allItems: List<MenuItemEntity>
    ): SmartMealResult {
        val people = peopleCount.coerceAtLeast(1)
        val excluded = Regex("كيس|رغيف|خبز|صوص|ثوم|شيبس|جبن أبو ولد")

        val mainPool = when (preference) {
            "meat" -> allItems.filter { it.category in MEAT_CATS }
            "pizza" -> allItems.filter { it.category in PIZZA_CATS }
            "rice" -> allItems.filter { it.category in RICE_CATS }
            else -> allItems.filter { it.category in MEAT_CATS || it.category in PIZZA_CATS || it.category in RICE_CATS }
        }.filter { it.price >= 300 && !excluded.containsMatchIn(it.name) }.shuffled()

        val saladPool = allItems.filter {
            it.category in SALAD_CATS && it.price >= 200 && !excluded.containsMatchIn(it.name)
        }.shuffled()

        val drinkPool = allItems.filter {
            it.category == "مشروبات" && it.price >= 150 &&
                Regex("عصير|كوكتيل|كوكا|ماء|شاي|قهوة").containsMatchIn(it.name)
        }.shuffled()

        val sweetPool = allItems.filter {
            it.category in SWEET_CATS && it.price >= 200 && !excluded.containsMatchIn(it.name)
        }.shuffled()

        val lines = mutableListOf<SmartComboLine>()
        var sum = 0
        fun fits(cost: Int): Boolean = budget <= 0 || (sum + cost <= budget)
        fun add(item: MenuItemEntity, qty: Int) {
            lines.add(SmartComboLine(item.id, item.name, item.price, qty))
            sum += item.price * qty
        }

        val mainsWanted = ((people + 1) / 2).coerceAtLeast(1)
        var addedMains = 0
        for (item in mainPool) {
            if (addedMains >= mainsWanted) break
            if (fits(item.price)) {
                add(item, 1)
                addedMains++
            }
        }

        if (addedMains == 0) {
            return SmartMealResult(
                title = "اقتراح الكاشير الذكي",
                lines = emptyList(),
                totalPrice = 0,
                remainingBudget = null,
                errorMessage = "ما لقينا وجبة رئيسية بهالميزانية، جرّب ترفع الميزانية قليلاً"
            )
        }

        if (people >= 3) {
            saladPool.firstOrNull { fits(it.price) }?.let { add(it, 1) }
        }
        val drink = drinkPool.firstOrNull { fits(it.price * people) } ?: drinkPool.firstOrNull { fits(it.price) }
        if (drink != null) {
            val qty = if (fits(drink.price * people)) people else 1
            add(drink, qty)
        }
        if (people >= 2) {
            sweetPool.firstOrNull { fits(it.price) }?.let { add(it, 1) }
        }

        return SmartMealResult(
            title = "اقتراح الكاشير الذكي ($people ${if (people == 1) "شخص" else "أشخاص"})",
            lines = lines,
            totalPrice = sum,
            remainingBudget = if (budget > 0) (budget - sum).coerceAtLeast(0) else null
        )
    }
}
