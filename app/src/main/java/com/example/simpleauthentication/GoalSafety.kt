package com.example.simpleauthentication

/** Accepted body measurements, shared by onboarding and Edit Profile. */
object ProfileLimits {
    const val AGE_MIN = 10
    const val AGE_MAX = 100
    const val HEIGHT_MIN = 100
    const val HEIGHT_MAX = 250
    const val WEIGHT_MIN = 30.0
    const val WEIGHT_MAX = 250.0
    const val NAME_LENGTH = 200
}

/** Must stay within the limits in firebase/firestore.rules, or the server rejects the meal. */
object MealLimits {
    const val NAME_LENGTH = 500
    const val KCAL_MAX = 1_000_000
}

/**
 * Hard limits on weight-loss goals. Unlike the 1,200 / 1,500 kcal recommendation in
 * [CalorieCalculator], which the user may confirm past, these can't be overridden.
 */
object GoalSafety {

    const val MIN_WEIGHT_LOSS_AGE = 18
    const val MIN_WEIGHT_LOSS_KCAL = 800

    enum class Block { UNDER_AGE, TARGET_TOO_LOW }

    /** Why this goal can't be saved, or null when it is allowed. Only weight loss is limited. */
    fun check(goalType: String, age: Int, targetKcal: Int): Block? = when {
        goalType != CalorieCalculator.GOAL_LOSE -> null
        age < MIN_WEIGHT_LOSS_AGE -> Block.UNDER_AGE
        targetKcal < MIN_WEIGHT_LOSS_KCAL -> Block.TARGET_TOO_LOW
        else -> null
    }

    fun messageRes(block: Block): Int = when (block) {
        Block.UNDER_AGE -> R.string.goal_block_under_age
        Block.TARGET_TOO_LOW -> R.string.goal_block_too_low
    }

    fun messageArg(block: Block): Int = when (block) {
        Block.UNDER_AGE -> MIN_WEIGHT_LOSS_AGE
        Block.TARGET_TOO_LOW -> MIN_WEIGHT_LOSS_KCAL
    }
}
