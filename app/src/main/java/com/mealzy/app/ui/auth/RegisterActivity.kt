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
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.mealzy.app.R
import com.mealzy.app.data.whenSaved
import com.mealzy.app.domain.ProfileLimits
import com.mealzy.app.ui.info.TermsActivity
import com.mealzy.app.ui.onboarding.OnboardingActivity

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val auth = FirebaseAuth.getInstance()
        val db = FirebaseFirestore.getInstance()

        val etFullName = findViewById<EditText>(R.id.etRegFullName)
        val etEmail = findViewById<EditText>(R.id.etRegEmail)
        val etUsername = findViewById<EditText>(R.id.etRegUsername)
        val etPassword = findViewById<EditText>(R.id.etRegPassword)
        val etConfirmPassword = findViewById<EditText>(R.id.etConfirmPassword)

        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val tvLogin = findViewById<TextView>(R.id.tvLogin)
        val cbTerms = findViewById<CheckBox>(R.id.cbTerms)
        val tvTermsLink = findViewById<TextView>(R.id.tvTermsLink)

        btnRegister.setOnClickListener {

            val fullName = etFullName.text.toString().trim().take(ProfileLimits.NAME_LENGTH)
            val email = etEmail.text.toString().trim()
            val username = etUsername.text.toString().trim().take(ProfileLimits.NAME_LENGTH)
            val password = etPassword.text.toString()
            val confirmPassword = etConfirmPassword.text.toString()

            if (fullName.isEmpty() || email.isEmpty() ||
                username.isEmpty() || password.isEmpty() ||
                confirmPassword.isEmpty()
            ) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()

            } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show()

            } else if (password != confirmPassword) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show()

            } else if (password.length < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()

            } else if (!cbTerms.isChecked) {
                Toast.makeText(this, "Please accept the Terms of Service", Toast.LENGTH_SHORT).show()

            } else {
                btnRegister.isEnabled = false

                auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->

                        if (task.isSuccessful) {
                            val user = auth.currentUser

                            if (user != null) {
                                val userData = HashMap<String, Any>()

                                userData["fullName"] = fullName
                                userData["email"] = email
                                userData["username"] = username
                                userData["profileCompleted"] = false

                                db.collection("users")
                                    .document(user.uid)
                                    .set(userData)
                                    .whenSaved(Unit) { result ->
                                        result.onFailure { e ->
                                            // Roll back so no auth account is left without a profile document.
                                            user.delete().addOnCompleteListener {
                                                auth.signOut()
                                                btnRegister.isEnabled = true
                                                Toast.makeText(
                                                    this,
                                                    "Error saving data: ${e.message}",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                            return@whenSaved
                                        }

                                        Toast.makeText(
                                            this,
                                            "Account created! Let's set up your profile.",
                                            Toast.LENGTH_SHORT
                                        ).show()

                                        val intent = Intent(
                                            this,
                                            OnboardingActivity::class.java
                                        )
                                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                                Intent.FLAG_ACTIVITY_CLEAR_TASK

                                        startActivity(intent)
                                        finish()
                                    }

                            } else {
                                btnRegister.isEnabled = true
                            }

                        } else {
                            btnRegister.isEnabled = true

                            Toast.makeText(
                                this,
                                task.exception?.localizedMessage ?: "Registration failed",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
            }
        }

        tvTermsLink.setOnClickListener {
            startActivity(Intent(this, TermsActivity::class.java))
        }

        tvLogin.setOnClickListener {
            finish()
        }
    }
}
