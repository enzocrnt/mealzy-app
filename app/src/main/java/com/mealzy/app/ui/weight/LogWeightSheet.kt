package com.mealzy.app.ui.weight

import android.app.Activity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.mealzy.app.R
import com.mealzy.app.data.WeightEntry
import com.mealzy.app.domain.ProfileLimits
import com.mealzy.app.domain.formatNumber
import com.mealzy.app.domain.toDecimalOrNull
import com.mealzy.app.ui.common.dayLabel
import com.mealzy.app.ui.common.openFully
import java.time.LocalDate
import kotlin.math.roundToInt

/** Asks for the weight on one day. [onPickDate] opens the calendar, which answers with [setDate]. */
class LogWeightSheet(
    activity: Activity,
    private val entries: List<WeightEntry>,
    private val today: LocalDate,
    date: LocalDate = today,
    private val onPickDate: (LocalDate) -> Unit,
    private val onSave: (date: LocalDate, kg: Double) -> Unit
) : BottomSheetDialog(activity) {

    private val view = layoutInflater.inflate(R.layout.sheet_log_weight, null)
    private val etKg = view.findViewById<EditText>(R.id.etWeightKg)
    private val tvDate = view.findViewById<TextView>(R.id.tvWeightDate)
    private val tvNote = view.findViewById<TextView>(R.id.tvWeightNote)
    private val btnSave = view.findViewById<Button>(R.id.btnWeightSave)

    private var date = date

    init {
        setContentView(view)
        openFully()
        view.findViewById<View>(R.id.btnWeightDate).setOnClickListener { onPickDate(this.date) }
        etKg.doAfterTextChanged { render() }
        btnSave.setOnClickListener {
            val kg = kg() ?: return@setOnClickListener
            onSave(this.date, kg)
            dismiss()
        }
        val known = saved() ?: entries.firstOrNull()
        known?.let { etKg.setText(formatNumber(it.kg)) }
        etKg.setSelection(etKg.text.length)
        render()
    }

    fun setDate(newDate: LocalDate) {
        date = newDate
        render()
    }

    private fun saved() = entries.firstOrNull { it.date == date }

    /** Kept to 0.1 kg. Null when the typed weight is not usable. */
    private fun kg(): Double? = etKg.text.toString().toDecimalOrNull()
        ?.let { (it * 10).roundToInt() / 10.0 }
        ?.takeIf { it in ProfileLimits.WEIGHT_MIN..ProfileLimits.WEIGHT_MAX }

    private fun render() {
        tvDate.text = dayLabel(date, today)
        val kg = kg()
        val old = saved()
        btnSave.isEnabled = kg != null
        tvNote.text = when {
            kg == null -> "Enter ${formatNumber(ProfileLimits.WEIGHT_MIN)} to " +
                "${formatNumber(ProfileLimits.WEIGHT_MAX)} kg"
            old != null -> "Replaces ${formatNumber(old.kg)} kg saved for this day"
            else -> "Weigh yourself at the same time of day for a clearer trend"
        }
    }
}
