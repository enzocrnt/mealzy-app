package com.mealzy.app.ui.common

import android.graphics.drawable.Drawable
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.mealzy.app.R
import com.mealzy.app.data.Meal
import com.mealzy.app.data.MealTypes

/**
 * Draws meals grouped by Breakfast / Lunch / Dinner / Snacks into [container].
 * manage = true  -> Edit + Delete buttons (Plan page)
 * manage = false -> Consume button (Home page)
 *
 * [onItemClick] makes the whole card tappable (used by the Home page).
 * [highlightId] outlines one meal's card (used when arriving from Home).
 */
class MealListView(
    private val container: LinearLayout,
    private val manage: Boolean,
    private val onConsume: (Meal) -> Unit = {},
    private val onEdit: (Meal) -> Unit = {},
    private val onDelete: (Meal) -> Unit = {},
    private val onCannotConsume: (Meal) -> Unit = {},
    private val onItemClick: ((Meal) -> Unit)? = null
) {

    private val icons = mapOf(
        MealTypes.BREAKFAST to "🍳", MealTypes.LUNCH to "🥗", MealTypes.DINNER to "🍲", MealTypes.SNACKS to "🍎"
    )

    var highlightId: String? = null
    private val rowsById = HashMap<String, View>()

    /** The card currently drawn for [id], or null if that meal is not in the list. */
    fun viewFor(id: String): View? = rowsById[id]

    /** consumeEnabled = false greys out Consume (e.g. future dates). */
    fun submit(meals: List<Meal>, consumeEnabled: Boolean = true) {
        val focus = focusedButton()
        container.removeAllViews()
        rowsById.clear()
        val inflater = LayoutInflater.from(container.context)

        for (type in MealTypes.ALL) {
            val group = meals.filter { it.mealType == type }
            if (group.isEmpty()) continue

            val header = inflater.inflate(R.layout.item_plan_header, container, false) as TextView
            header.text = "${icons[type].orEmpty()} $type"
            header.contentDescription = type
            container.addView(header)

            for (meal in group) {
                val row = inflater.inflate(R.layout.item_plan_meal, container, false)
                bindItem(row, meal, consumeEnabled)
                container.addView(row)
                rowsById[meal.id] = row
            }
        }
        focus?.let(::restoreFocus)
    }

    private class Focus(val mealId: String, val viewId: Int, val spoken: Boolean)

    /** Where a screen reader or keyboard is in this list, so that redrawing doesn't lose the place. */
    private fun focusedButton(): Focus? {
        for ((id, row) in rowsById) {
            val views = listOf(row) + BUTTONS.map { row.findViewById<View>(it) }
            val view = views.firstOrNull { it.isAccessibilityFocused || it.isFocused } ?: continue
            return Focus(id, view.id, view.isAccessibilityFocused)
        }
        return null
    }

    private fun restoreFocus(focus: Focus) {
        // The meal may have been deleted: then go to the top of the list.
        val row = rowsById[focus.mealId]
        val view = row?.findViewById<View>(focus.viewId) ?: row ?: container.getChildAt(0) ?: return
        view.post {
            if (focus.spoken) {
                view.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null)
            } else {
                view.requestFocus()
            }
        }
    }

    private fun bindItem(row: View, meal: Meal, consumeEnabled: Boolean) {
        val icon = row.findViewById<TextView>(R.id.tvPlanIcon)
        val name = row.findViewById<TextView>(R.id.tvPlanName)
        val kcal = row.findViewById<TextView>(R.id.tvPlanKcal)
        val consume = row.findViewById<Button>(R.id.btnPlanConsume)
        val edit = row.findViewById<ImageButton>(R.id.btnPlanEdit)
        val delete = row.findViewById<ImageButton>(R.id.btnPlanDelete)

        icon.text = FoodIcons.emojiFor(meal.name)
        name.text = meal.name

        val consumedTag =
            if (manage && meal.isConsumed) " · Consumed ✓" else ""
        kcal.text = "${formatInt(meal.kcal)} kcal$consumedTag"

        val res = row.resources
        edit.contentDescription = res.getString(R.string.edit_named, meal.name)
        delete.contentDescription = res.getString(R.string.delete_named, meal.name)
        consume.contentDescription =
            res.getString(if (meal.isConsumed) R.string.consumed_named else R.string.consume_named, meal.name)

        if (meal.id == highlightId) {
            row.setBackgroundResource(R.drawable.bg_option_selected)
        }

        val clickHandler = onItemClick
        if (clickHandler != null) {
            row.isClickable = true
            row.isFocusable = true
            row.foreground = selectableForeground(row)
            row.setOnClickListener { clickHandler(meal) }
        }

        if (manage) {
            consume.isVisible = false
            edit.isVisible = true
            delete.isVisible = true
            edit.setOnClickListener { onEdit(meal) }
            delete.setOnClickListener { onDelete(meal) }
        } else {
            edit.isVisible = false
            delete.isVisible = false
            consume.isVisible = true

            if (meal.isConsumed) {
                consume.text = "Consumed ✓"
                consume.isEnabled = false
            } else {
                consume.text = "Consume"
                // Stays tappable on other days so it can explain why it can't be used.
                consume.isEnabled = true
                consume.alpha = if (consumeEnabled) 1f else 0.5f
                consume.setOnClickListener {
                    if (!consumeEnabled) {
                        onCannotConsume(meal)
                        return@setOnClickListener
                    }
                    consume.isEnabled = false // blocks double taps right away
                    onConsume(meal)
                }
            }
        }
    }

    private companion object {
        val BUTTONS = listOf(R.id.btnPlanConsume, R.id.btnPlanEdit, R.id.btnPlanDelete)
    }

    private fun selectableForeground(view: View): Drawable? {
        val tv = TypedValue()
        view.context.theme.resolveAttribute(android.R.attr.selectableItemBackground, tv, true)
        return ContextCompat.getDrawable(view.context, tv.resourceId)
    }
}
