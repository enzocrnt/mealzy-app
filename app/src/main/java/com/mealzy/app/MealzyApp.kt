package com.mealzy.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class MealzyApp : Application() {

    val container by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }
}
