package com.mealzy.app.ui.profile

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.mealzy.app.R
import com.mealzy.app.data.UserProfile
import com.mealzy.app.domain.CalorieCalculator
import com.mealzy.app.domain.formatNumber
import com.mealzy.app.ui.Router
import com.mealzy.app.ui.auth.LoginActivity
import com.mealzy.app.ui.common.AppToast
import com.mealzy.app.ui.common.BottomNav
import com.mealzy.app.ui.common.collectWhileStarted
import com.mealzy.app.ui.common.formatInt
import com.mealzy.app.ui.common.padForSystemBars
import com.mealzy.app.ui.common.screenViewModel
import com.mealzy.app.ui.history.HistoryActivity
import com.mealzy.app.ui.info.AboutActivity
import com.mealzy.app.ui.info.TermsActivity
import com.mealzy.app.ui.weight.WeightActivity

class ProfileActivity : AppCompatActivity() {

    private val viewModel by screenViewModel { ProfileViewModel(it.auth, it.users) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profile)
        padForSystemBars()
        BottomNav.setup(this, BottomNav.Tab.PROFILE)

        opens(R.id.btnEditProfile, EditProfileActivity::class.java)
        opens(R.id.btnWeight, WeightActivity::class.java)
        opens(R.id.btnHistory, HistoryActivity::class.java)
        opens(R.id.btnInformation, AboutActivity::class.java)
        opens(R.id.btnTerms, TermsActivity::class.java)

        findViewById<View>(R.id.btnChangePassword).setOnClickListener {
            ChangePasswordDialog(this, viewModel).show()
        }
        findViewById<View>(R.id.btnLogout).setOnClickListener {
            viewModel.signOut()
            Router.goTo(this, LoginActivity::class.java)
        }

        // Shown right away; the profile replaces it when it arrives.
        findViewById<TextView>(R.id.tvProfileEmail).text = viewModel.email

        collectWhileStarted(viewModel.profile) { profile -> profile?.let(::render) }
        collectWhileStarted(viewModel.loadErrors) { e ->
            AppToast.error(this, "Couldn't load your profile", e.message)
        }
    }

    override fun onStart() {
        super.onStart()
        Router.requireSignIn(this)
    }

    override fun onResume() {
        super.onResume()
        AppToast.showPending(this)
    }

    private fun opens(viewId: Int, screen: Class<out Activity>) =
        findViewById<View>(viewId).setOnClickListener { startActivity(Intent(this, screen)) }

    private fun render(profile: UserProfile) {
        findViewById<TextView>(R.id.tvProfileName).text = profile.fullName.ifEmpty { "User" }
        findViewById<TextView>(R.id.tvProfileEmail).text = profile.email.ifEmpty { viewModel.email }

        findViewById<TextView>(R.id.tvStatGoal).text = profile.dailyCalorieGoal?.let(::formatInt) ?: "—"
        findViewById<TextView>(R.id.tvStatWeight).text = profile.weightKg?.let(::formatNumber) ?: "—"
        findViewById<TextView>(R.id.tvStatTarget).text = when (profile.goalType) {
            CalorieCalculator.GOAL_LOSE -> "Lose"
            CalorieCalculator.GOAL_GAIN -> "Gain"
            CalorieCalculator.GOAL_MAINTAIN -> "Maintain"
            else -> "—"
        }

        val plan = planText(profile)
        val tvPlan = findViewById<TextView>(R.id.tvProfilePlan)
        tvPlan.text = plan
        tvPlan.visibility = if (plan.isEmpty()) View.GONE else View.VISIBLE
    }

    /** e.g. "Moderately Active · lose 0.5 kg/week" */
    private fun planText(profile: UserProfile): String {
        val pace = profile.weeklySpeed?.let(::formatNumber)
        val goal = when (profile.goalType) {
            CalorieCalculator.GOAL_LOSE -> pace?.let { "lose $it kg/week" }
            CalorieCalculator.GOAL_GAIN -> pace?.let { "gain $it kg/week" }
            CalorieCalculator.GOAL_MAINTAIN -> "maintain weight"
            else -> null
        }
        return listOfNotNull(profile.activityLevel?.ifEmpty { null }, goal).joinToString(" · ")
    }
}
