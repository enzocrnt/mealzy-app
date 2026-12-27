package com.mealzy.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

open class MealzyApp : Application() {

    open val container: AppContainer by lazy { FirebaseAppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }
}
