package com.mealzy.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class MealzyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }
}
