package com.mealzy.app.domain

import java.util.Locale
import kotlin.math.roundToInt

/** How much of a food someone eats, and what that comes to. */
data class Portion(val unit: Unit, val amount: Double, val count: Int = 1) {

    enum class Unit(val min: Double, val max: Double) {
        /** Foods whose calories are per 100 g. [count] is the number of equal portions. */
        GRAMS(1.0, 5000.0),
        SERVINGS(0.25, 20.0)
    }

    val isValid: Boolean get() = amount in unit.min..unit.max && count in 1..MAX_COUNT

    /** [baseKcal] is per 100 g or per serving. */
    fun kcal(baseKcal: Int): Int {
        val one = if (unit == Unit.GRAMS) baseKcal * amount / 100.0 else baseKcal * amount
        return (one * count).roundToInt()
    }

    /** "Rice (150 g) × 2", "Adobo × 1.5" */
    fun label(food: String): String = when (unit) {
        Unit.GRAMS -> "$food (${number(amount)} g)" + if (count > 1) " × $count" else ""
        Unit.SERVINGS -> if (amount == 1.0) food else "$food × ${number(amount)}"
    }

    private fun number(v: Double) = String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')

    companion object {
        const val MAX_COUNT = 20
    }
}
