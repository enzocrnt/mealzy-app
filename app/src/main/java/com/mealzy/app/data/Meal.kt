package com.mealzy.app.data

import com.google.firebase.Timestamp

object MealStatus {
    const val PLANNED = "planned"
    const val CONSUMED = "consumed"
}

/** The meal types in the order they are shown. Also the values stored in Firestore. */
object MealTypes {
    const val BREAKFAST = "Breakfast"
    const val LUNCH = "Lunch"
    const val DINNER = "Dinner"
    const val SNACKS = "Snacks"
    val ALL = listOf(BREAKFAST, LUNCH, DINNER, SNACKS)
}

data class Meal(
    val id: String = "",
    val date: String,          // "yyyy-MM-dd"
    val mealType: String,      // one of MealTypes
    val name: String,
    val kcal: Int,
    val createdAt: Timestamp = Timestamp.now(),
    val status: String = MealStatus.CONSUMED
) {
    val isConsumed: Boolean get() = status == MealStatus.CONSUMED
}

/** What counts toward the daily goal: only consumed meals, never planned ones. */
data class ConsumedTotal(val kcal: Int, val mealCount: Int)

fun List<Meal>.consumedTotal(): ConsumedTotal =
    filter { it.isConsumed }.let { eaten -> ConsumedTotal(eaten.sumOf { it.kcal }, eaten.size) }
