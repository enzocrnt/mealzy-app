package com.mealzy.app.data

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.mealzy.app.ui.home.MealPlanActivity

object MealStatus {
    const val PLANNED = "planned"
    const val CONSUMED = "consumed"
}

data class Meal(
    val id: String = "",
    val date: String,          // "yyyy-MM-dd"
    val mealType: String,      // "Breakfast" / "Lunch" / "Dinner" / "Snacks"
    val name: String,
    val kcal: Int,
    val createdAt: Timestamp = Timestamp.now(),
    val status: String = MealStatus.CONSUMED
)

object MealRepository {

    private fun db() = FirebaseFirestore.getInstance()

    private fun currentUid(): String? = FirebaseAuth.getInstance().currentUser?.uid

    private fun mealsCollection(uid: String) =
        db().collection("users").document(uid).collection("meals")

    private fun DocumentSnapshot.toMeal(): Meal = Meal(
        id = id,
        date = getString("date") ?: "",
        mealType = getString("mealType") ?: "",
        name = getString("name") ?: "",
        kcal = (get("kcal") as? Number)?.toInt() ?: 0,
        createdAt = getTimestamp("createdAt") ?: Timestamp(0, 0),
        status = getString("status") ?: MealStatus.CONSUMED
    )

    /**
     * Saves [meal] under users/{uid}/meals. The [Meal.id] you pass is ignored;
     * Firestore generates the document id, which is returned on success.
     */
    fun addMeal(meal: Meal, onDone: (Result<String>) -> Unit) {
        val uid = currentUid()
        if (uid == null) {
            onDone(Result.failure(IllegalStateException("Not logged in")))
            return
        }

        val doc = mealsCollection(uid).document()
        val data = hashMapOf<String, Any>(
            "date" to meal.date,
            "mealType" to meal.mealType,
            "name" to meal.name,
            "kcal" to meal.kcal,
            "createdAt" to meal.createdAt,
            "status" to meal.status
        )

        doc.set(data)
            .whenSaved(doc.id, onDone)
    }

    /**
     * Updates name, kcal and mealType of an existing meal (used by the edit sheet).
     * date, createdAt and status are untouched.
     */
    fun updateMealDetails(
        id: String,
        name: String,
        kcal: Int,
        mealType: String,
        onDone: (Result<Unit>) -> Unit
    ) {
        val uid = currentUid()
        if (uid == null) {
            onDone(Result.failure(IllegalStateException("Not logged in")))
            return
        }

        val updates = hashMapOf<String, Any>(
            "name" to name,
            "kcal" to kcal,
            "mealType" to mealType
        )

        mealsCollection(uid).document(id)
            .update(updates)
            .whenSaved(Unit, onDone)
    }

    fun deleteMeal(id: String, onDone: (Result<Unit>) -> Unit) {
        val uid = currentUid()
        if (uid == null) {
            onDone(Result.failure(IllegalStateException("Not logged in")))
            return
        }

        mealsCollection(uid).document(id)
            .delete()
            .whenSaved(Unit, onDone)
    }

    /**
     * Marks a meal as consumed. Setting the same status twice changes nothing, so a double tap
     * can never count a meal twice, and a plain write (unlike a transaction) also works offline.
     */
    fun consumeMeal(id: String, onDone: (Result<Unit>) -> Unit) {
        val uid = currentUid()
        if (uid == null) {
            onDone(Result.failure(IllegalStateException("Not logged in")))
            return
        }

        mealsCollection(uid).document(id)
            .update("status", MealStatus.CONSUMED)
            .whenSaved(Unit, onDone)
    }

    /** Meals for [date] ("yyyy-MM-dd"), oldest first. Errors are passed to [onError]. */
    fun getMealsForDate(
        date: String,
        onResult: (List<Meal>) -> Unit,
        onError: (Exception) -> Unit = {}
    ) {
        val uid = currentUid()
        if (uid == null) {
            onError(IllegalStateException("Not logged in"))
            return
        }
        queryByDate(uid, date, onResult, onError)
    }

    /**
     * Kept so MealPlanActivity keeps compiling unchanged.
     * Prefer [getMealsForDate] in new code.
     */
    fun loadMealsForDate(
        uid: String,
        date: String,
        onResult: (List<Meal>) -> Unit,
        onError: (Exception) -> Unit
    ) = queryByDate(uid, date, onResult, onError)

    // Sorting happens client-side so no composite Firestore index is needed.
    // Seconds then nanoseconds, so meals logged in the same second keep a stable order.
    private fun queryByDate(
        uid: String,
        date: String,
        onResult: (List<Meal>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        mealsCollection(uid)
            .whereEqualTo("date", date)
            .get()
            .addOnSuccessListener { snapshot ->
                onResult(
                    snapshot.documents
                        .map { it.toMeal() }
                        .sortedWith(
                            compareBy<Meal>({ it.createdAt.seconds }, { it.createdAt.nanoseconds })
                        )
                )
            }
            .addOnFailureListener { onError(it) }
    }
}

private const val SERVER_WAIT_MS = 4_000L

/**
 * Reports a Firestore write exactly once.
 *
 * Firestore stores a write on the device straight away but only completes its [Task] when the
 * server confirms it, which never happens while offline. So the write counts as saved once it is
 * queued: immediately when offline, or after [SERVER_WAIT_MS] on a connection that is not answering.
 * Firestore syncs it later. A rejection that arrives in time is still reported as a failure.
 */
fun <T> Task<Void>.whenSaved(value: T, onDone: (Result<T>) -> Unit) {
    val handler = Handler(Looper.getMainLooper())
    // Dropped after use: offline, the task outlives the screen and would keep it in memory.
    var callback: ((Result<T>) -> Unit)? = onDone
    fun report(result: Result<T>) {
        val done = callback ?: return
        callback = null
        handler.removeCallbacksAndMessages(null)
        done(result)
    }

    addOnSuccessListener { report(Result.success(value)) }
    addOnFailureListener {
        if (callback == null) Log.w("Mealzy", "Server rejected a write that was already queued", it)
        report(Result.failure(it))
    }

    val online = NetworkUtils.isOnline(FirebaseApp.getInstance().applicationContext)
    handler.postDelayed({ report(Result.success(value)) }, if (online) SERVER_WAIT_MS else 0L)
}
