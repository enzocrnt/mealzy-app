package com.mealzy.app.ui.planner

import android.content.Context
import android.graphics.Color
import android.widget.EditText
import android.widget.FrameLayout
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.mealzy.app.R
import com.mealzy.app.domain.MealLimits
import com.mealzy.app.ui.common.formatInt

/** The typed calories, or null when they are outside the accepted range. */
internal fun EditText.kcalOrNull(): Int? = text.toString().trim().toIntOrNull()
    ?.takeIf { it in 1..MealLimits.KCAL_MAX }

internal fun Context.kcalRangeMessage(): String =
    getString(R.string.meal_kcal_range, formatInt(MealLimits.KCAL_MAX))

/** Lets the sheet's own rounded background (bg_sheet) show, and opens it fully. */
internal fun BottomSheetDialog.openFully() = setOnShowListener {
    findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)?.let { sheet ->
        sheet.setBackgroundColor(Color.TRANSPARENT)
        BottomSheetBehavior.from(sheet).apply {
            skipCollapsed = true
            state = BottomSheetBehavior.STATE_EXPANDED
        }
    }
}
