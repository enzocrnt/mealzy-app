package com.mealzy.app.ui.planner

import android.app.Dialog
import android.content.Context
import android.view.LayoutInflater
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.core.view.isVisible
import com.mealzy.app.R
import com.mealzy.app.ui.common.cardDialog

/** Asks for a food that isn't in the lists. Stays open until the input is usable. */
fun customMealDialog(
    context: Context,
    mealType: String,
    onAdd: (name: String, kcal: Int) -> Unit
): Dialog {
    val view = LayoutInflater.from(context).inflate(R.layout.dialog_custom_meal, null)
    val etName = view.findViewById<EditText>(R.id.etCustomName)
    val etKcal = view.findViewById<EditText>(R.id.etCustomKcal)
    val tvError = view.findViewById<TextView>(R.id.tvCustomError)
    view.findViewById<TextView>(R.id.tvCustomType).text = "For $mealType"

    val dialog = cardDialog(context, view)
    dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    view.findViewById<Button>(R.id.btnCustomCancel).setOnClickListener { dialog.dismiss() }
    view.findViewById<Button>(R.id.btnCustomAdd).setOnClickListener {
        val name = etName.text.toString().trim()
        val kcal = etKcal.kcalOrNull()
        if (name.isNotEmpty() && kcal != null) {
            onAdd(name, kcal)
            dialog.dismiss()
        } else {
            tvError.text = if (name.isEmpty()) "Enter a food name" else context.kcalRangeMessage()
            tvError.isVisible = true
        }
    }
    return dialog
}
