package com.mealzy.app.domain

import java.util.Locale

/** At most two decimals: 1.0 -> "1", 0.5 -> "0.5", 0.25 -> "0.25" */
fun formatNumber(v: Double): String =
    String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')

/** Reads a typed number, with a decimal point or comma. */
fun String.toDecimalOrNull(): Double? = trim().replace(',', '.').toDoubleOrNull()
