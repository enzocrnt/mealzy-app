package com.mealzy.app

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.mealzy.app.data.AuthRepository
import com.mealzy.app.data.FirebaseAuthRepository
import com.mealzy.app.data.FirestoreMealRepository
import com.mealzy.app.data.FirestoreUserRepository
import com.mealzy.app.data.MealRepository
import com.mealzy.app.data.NetworkUtils
import com.mealzy.app.data.OnlineFoodSource
import com.mealzy.app.data.UsdaFoodSource
import com.mealzy.app.data.UserRepository
import com.mealzy.app.data.WriteAwaiter

/** Creates the app's shared objects once. Screens get them through their view models. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    val isOnline: () -> Boolean = { NetworkUtils.isOnline(appContext) }

    private val firebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private val writes = WriteAwaiter(isOnline)

    val auth: AuthRepository by lazy { FirebaseAuthRepository(firebaseAuth) }
    val users: UserRepository by lazy { FirestoreUserRepository(firebaseAuth, firestore, writes) }
    val meals: MealRepository by lazy { FirestoreMealRepository(firebaseAuth, firestore, writes) }
    val onlineFoods: OnlineFoodSource by lazy { UsdaFoodSource(BuildConfig.USDA_API_KEY) }
}
