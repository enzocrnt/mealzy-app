package com.mealzy.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Button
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

class LoginActivity : AppCompatActivity() {

    private val viewModel by screenViewModel { LoginViewModel(it.auth) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)
        padForSystemBars()

        val email = findViewById<EditText>(R.id.etEmail)
        val password = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        btnLogin.setOnClickListener {
            viewModel.signIn(email.text.toString(), password.text.toString())
        }
        findViewById<TextView>(R.id.tvRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        collectWhileStarted(viewModel.busy) { btnLogin.isEnabled = !it }
        collectWhileStarted(viewModel.events) { event ->
            when (event) {
                LoginEvent.MissingFields -> toast("Please fill in all fields")
                LoginEvent.Success -> toast("Login successful!")
                is LoginEvent.Failed -> toast(event.cause.localizedMessage ?: "Login failed")
            }
        }
        // Leaves this screen whenever someone is signed in, also after a rotation during login.
        collectWhileStarted(viewModel.signedIn) { if (it) Router.open(this) }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
