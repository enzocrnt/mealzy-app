package com.mealzy.app.ui.common

import android.graphics.Color
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.mealzy.app.R
import com.mealzy.app.domain.CalorieCalculator
import com.mealzy.app.domain.GoalPlan

private enum class Tone { INFO, WARNING, ERROR }

fun paceRangeMessage(): String =
    "Enter a pace between ${formatNumber(CalorieCalculator.PACE_MIN)} and " +
        "${formatNumber(CalorieCalculator.PACE_MAX)} kg/week"

/** The typed pace is missing or outside the allowed range. */
fun TextView.showPaceRangeError() = showFeedback("${paceRangeMessage()}.", Tone.ERROR)

/** What the pace gives, a warning when the target is under the minimum, or why it isn't allowed. */
fun TextView.showPaceFeedback(plan: GoalPlan) {
    val target = formatInt(plan.targetKcal)
    val floor = formatInt(plan.floorKcal)
    when {
        plan.block != null ->
            showFeedback(context.getString(plan.block.message, plan.block.limit), Tone.ERROR)

        !plan.belowFloor -> showFeedback("This gives you about $target kcal/day.", Tone.INFO)

        plan.safePace >= CalorieCalculator.PACE_MIN -> showFeedback(
            "At this pace your target would be $target kcal, below the $floor kcal minimum. " +
                "Your fastest safe pace is ${formatNumber(plan.safePace)} kg/week.",
            Tone.WARNING
        )

        else -> showFeedback(
            "Your target would be $target kcal, below the $floor kcal minimum, " +
                "and no safe pace is available.",
            Tone.WARNING
        )
    }
}

private fun TextView.showFeedback(message: String, tone: Tone) {
    text = message
    when (tone) {
        Tone.INFO -> {
            setBackgroundResource(R.drawable.bg_card_mint)
            setTextColor(ContextCompat.getColor(context, R.color.mealzy_text))
        }
        Tone.WARNING -> {
            setBackgroundResource(R.drawable.bg_warning)
            setTextColor(Color.parseColor("#7A5B00"))
        }
        Tone.ERROR -> {
            setBackgroundResource(R.drawable.bg_error)
            setTextColor(ContextCompat.getColor(context, R.color.mealzy_danger))
        }
    }
    visibility = View.VISIBLE
}
