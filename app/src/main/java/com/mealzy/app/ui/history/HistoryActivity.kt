package com.mealzy.app.ui.history

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mealzy.app.R
import com.mealzy.app.ui.Router
import com.mealzy.app.ui.common.collectWhileStarted
import com.mealzy.app.ui.common.padForSystemBars
import com.mealzy.app.ui.common.screenViewModel
import com.mealzy.app.ui.home.HomeActivity

class HistoryActivity : AppCompatActivity() {

    private val viewModel by screenViewModel { HistoryViewModel(it.meals, it.users) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_history)
        padForSystemBars()

        val adapter = HistoryAdapter { day ->
            startActivity(Intent(this, HomeActivity::class.java).putExtra("date", day.date))
        }
        val rv = findViewById<RecyclerView>(R.id.rvHistory)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        val tvEmpty = findViewById<TextView>(R.id.tvHistoryEmpty)
        val btnOlder = findViewById<Button>(R.id.btnHistoryOlder)
        btnOlder.setOnClickListener { viewModel.showOlder() }
        findViewById<Button>(R.id.btnHistoryBack).setOnClickListener { finish() }

        collectWhileStarted(viewModel.state) { state ->
            state.days?.let { adapter.submit(it, state.goal) }
            tvEmpty.text = getString(R.string.history_empty, state.windowDays)
            tvEmpty.visibility = if (state.days?.isEmpty() == true) View.VISIBLE else View.GONE
            btnOlder.visibility = if (state.hasOlder) View.VISIBLE else View.GONE
            btnOlder.isEnabled = !state.loading
        }
        collectWhileStarted(viewModel.loadErrors) { e ->
            Toast.makeText(this, "Unable to load history: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onStart() {
        super.onStart()
        if (Router.requireSignIn(this)) viewModel.refresh()
    }
}
