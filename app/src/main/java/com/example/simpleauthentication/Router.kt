package com.example.simpleauthentication

import android.app.Activity
import android.content.Intent
import androidx.appcompat.app.AlertDialog
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object Router {

    fun route(activity: Activity) {
        val user = FirebaseAuth.getInstance().currentUser

        if (user == null) {
            go(activity, MainActivity::class.java)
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
                    go(activity, MealPlanActivity::class.java)
                } else {
                    go(activity, InfosActivity::class.java)
                }
            }
            .addOnFailureListener { showRetry(activity) }
    }

    /** Still signed in, the profile just can't be read (e.g. first launch without internet). */
    private fun showRetry(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        AlertDialog.Builder(activity)
            .setTitle("Can't reach Mealzy")
            .setMessage("Check your internet connection and try again.")
            .setCancelable(false)
            .setPositiveButton("Try again") { _, _ -> route(activity) }
            .setNegativeButton("Log out") { _, _ ->
                FirebaseAuth.getInstance().signOut()
                go(activity, MainActivity::class.java)
            }
            .show()
    }

    private fun go(activity: Activity, target: Class<out Activity>) {
        // Stop if the user already left. A rotation also destroys the activity, but the user is
        // still here and the recreated login screen would not navigate by itself.
        if (activity.isFinishing || (activity.isDestroyed && !activity.isChangingConfigurations)) return
        val intent = Intent(activity, target)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        activity.startActivity(intent)
        activity.finish()
    }
}