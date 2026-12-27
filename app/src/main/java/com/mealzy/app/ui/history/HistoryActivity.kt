package com.mealzy.app.ui.history

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.mealzy.app.R
import com.mealzy.app.ui.Router
import com.mealzy.app.ui.home.MealPlanActivity
import java.time.LocalDate

class HistoryActivity : AppCompatActivity() {

    private lateinit var adapter: HistoryAdapter
    private lateinit var tvEmpty: TextView
    private lateinit var btnOlder: Button

    /** History is read in windows of days, so opening it never downloads every meal ever logged. */
    private var windowDays = WINDOW_DAYS
    private var loadToken = 0

    private companion object {
        const val WINDOW_DAYS = 30L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_history)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        tvEmpty = findViewById(R.id.tvHistoryEmpty)

        adapter = HistoryAdapter { day ->
            val intent = Intent(this, MealPlanActivity::class.java)
            intent.putExtra("date", day.date) // yyyy-MM-dd
            startActivity(intent)
        }

        val rv = findViewById<RecyclerView>(R.id.rvHistory)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        btnOlder = findViewById(R.id.btnHistoryOlder)
        btnOlder.setOnClickListener {
            windowDays += WINDOW_DAYS
            loadHistory()
        }

        findViewById<Button>(R.id.btnHistoryBack).setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        loadHistory()
    }

    private fun loadHistory() {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            Router.route(this)
            return
        }

        val token = ++loadToken
        val cutoff = LocalDate.now().minusDays(windowDays - 1).toString()
        btnOlder.isEnabled = false

        val userRef = FirebaseFirestore.getInstance().collection("users").document(user.uid)
        showOlderButton(userRef, cutoff, token) // needs nothing from the reads below

        userRef.get()
            .addOnSuccessListener { userDoc ->
                val goal = (userDoc.get("dailyCalorieGoal") as? Number)?.toInt() ?: 2000

                // A range on one field needs no composite index; grouping/sorting is client-side.
                userRef.collection("meals").whereGreaterThanOrEqualTo("date", cutoff).get()
                    .addOnSuccessListener { snapshot ->
                        if (token != loadToken) return@addOnSuccessListener // a newer load replaced this
                        val days = snapshot.documents
                            .mapNotNull { d ->
                                val date = d.getString("date") ?: return@mapNotNull null
                                if (d.getString("status") == "planned") return@mapNotNull null
                                date to ((d.get("kcal") as? Number)?.toInt() ?: 0)
                            }
                            .groupBy({ it.first }, { it.second })
                            .map { (date, kcals) -> DayTotal(date, kcals.sum(), kcals.size) }
                            .sortedByDescending { it.date } // yyyy-MM-dd sorts correctly as text

                        adapter.submit(days, goal)
                        tvEmpty.text = getString(R.string.history_empty, windowDays)
                        tvEmpty.visibility = if (days.isEmpty()) View.VISIBLE else View.GONE
                    }
                    .addOnFailureListener { e ->
                        if (token != loadToken) return@addOnFailureListener
                        btnOlder.isEnabled = true
                        Toast.makeText(this, "Unable to load history: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            }
            .addOnFailureListener { e ->
                if (token != loadToken) return@addOnFailureListener
                btnOlder.isEnabled = true
                Toast.makeText(this, "Unable to load profile: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    /** The button only stays while there is at least one meal before [cutoff]. */
    private fun showOlderButton(userRef: DocumentReference, cutoff: String, token: Int) {
        userRef.collection("meals").whereLessThan("date", cutoff).limit(1).get()
            .addOnSuccessListener { older ->
                if (token != loadToken) return@addOnSuccessListener
                btnOlder.isEnabled = true
                btnOlder.visibility = if (older.isEmpty) View.GONE else View.VISIBLE
            }
            .addOnFailureListener { if (token == loadToken) btnOlder.isEnabled = true }
    }
}
