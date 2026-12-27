package com.mealzy.app.domain

import kotlin.math.roundToInt

/** Grams of each macronutrient. A food without complete data has no [Macros] at all, never zeros. */
data class Macros(val protein: Double, val carbs: Double, val fat: Double) {

    operator fun plus(other: Macros) =
        Macros(protein + other.protein, carbs + other.carbs, fat + other.fat)

    /** Rounded to 0.1 g and kept inside what Firestore accepts. */
    operator fun times(factor: Double) =
        Macros(scaled(protein, factor), scaled(carbs, factor), scaled(fat, factor))

    private fun scaled(grams: Double, factor: Double) =
        ((grams * factor * 10).coerceAtMost(MealLimits.MACRO_MAX * 10.0).roundToInt()) / 10.0
}
