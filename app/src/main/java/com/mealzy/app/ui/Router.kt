package com.mealzy.app.ui

import android.app.Activity
import android.content.Intent
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.mealzy.app.ui.auth.LoginActivity
import com.mealzy.app.ui.common.AppDialog
import com.mealzy.app.ui.home.HomeActivity
import com.mealzy.app.ui.onboarding.OnboardingActivity

object Router {

    fun route(activity: Activity) {
        val user = FirebaseAuth.getInstance().currentUser

        if (user == null) {
            go(activity, LoginActivity::class.java)
            return
        }

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener { document ->
                val completed = document.exists() &&
                        document.getBoolean("profileCompleted") == true

                if (completed) {
                    go(activity, HomeActivity::class.java)
                } else {
                    go(activity, OnboardingActivity::class.java)
                }
            }
            .addOnFailureListener { showRetry(activity) }
    }

    /** Still signed in, the profile just can't be read (e.g. first launch without internet). */
    private fun showRetry(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        AppDialog.retry(
            context = activity,
            title = "Can't reach Mealzy",
            message = "Check your internet connection and try again.",
            cancelText = "Log out",
            onRetry = { route(activity) },
            onCancel = {
                FirebaseAuth.getInstance().signOut()
                go(activity, LoginActivity::class.java)
            }
        )
    }

    private fun go(activity: Activity, target: Class<out Activity>) {
        // Closed, or replaced by a rotation: the recreated splash or login screen routes by itself.
        if (activity.isFinishing || activity.isDestroyed) return
        val intent = Intent(activity, target)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        activity.startActivity(intent)
        activity.finish()
    }
}
