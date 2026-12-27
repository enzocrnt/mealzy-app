package com.mealzy.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.mealzy.app.R
import com.mealzy.app.ui.Router
import com.mealzy.app.ui.common.collectWhileStarted
import com.mealzy.app.ui.common.padForSystemBars
import com.mealzy.app.ui.common.screenViewModel
import com.mealzy.app.ui.info.TermsActivity
import com.mealzy.app.ui.onboarding.OnboardingActivity

class RegisterActivity : AppCompatActivity() {

    private val viewModel by screenViewModel {
        RegisterViewModel(it.auth, it.users) { email -> Patterns.EMAIL_ADDRESS.matcher(email).matches() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)
        padForSystemBars()

        fun textOf(id: Int) = findViewById<EditText>(id).text.toString()

        val btnRegister = findViewById<Button>(R.id.btnRegister)
        btnRegister.setOnClickListener {
            viewModel.register(
                RegisterForm(
                    fullName = textOf(R.id.etRegFullName),
                    email = textOf(R.id.etRegEmail),
                    username = textOf(R.id.etRegUsername),
                    password = textOf(R.id.etRegPassword),
                    confirmPassword = textOf(R.id.etConfirmPassword),
                    termsAccepted = findViewById<CheckBox>(R.id.cbTerms).isChecked
                )
            )
        }
        findViewById<TextView>(R.id.tvTermsLink).setOnClickListener {
            startActivity(Intent(this, TermsActivity::class.java))
        }
        findViewById<TextView>(R.id.tvLogin).setOnClickListener { finish() }

        collectWhileStarted(viewModel.busy) { btnRegister.isEnabled = !it }
        collectWhileStarted(viewModel.events, ::onEvent)
    }

    private fun onEvent(event: RegisterEvent) = when (event) {
        is RegisterEvent.Invalid -> toast(
            when (event.problem) {
                RegisterProblem.MISSING_FIELDS -> "Please fill in all fields"
                RegisterProblem.BAD_EMAIL -> "Please enter a valid email address"
                RegisterProblem.PASSWORD_MISMATCH -> "Passwords do not match"
                RegisterProblem.PASSWORD_TOO_SHORT ->
                    "Password must be at least $PASSWORD_MIN_LENGTH characters"
                RegisterProblem.TERMS -> "Please accept the Terms of Service"
            }
        )
        is RegisterEvent.AccountFailed -> toast(event.cause.localizedMessage ?: "Registration failed")
        is RegisterEvent.ProfileFailed -> toast("Error saving data: ${event.cause.message}")
        RegisterEvent.Registered -> {
            toast("Account created! Let's set up your profile.")
            Router.goTo(this, OnboardingActivity::class.java)
        }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
