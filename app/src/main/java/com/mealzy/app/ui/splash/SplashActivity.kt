package com.mealzy.app.ui.splash

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.mealzy.app.R
import com.mealzy.app.ui.Router

class SplashActivity : AppCompatActivity() {

    private companion object {
        /** Long enough to read the logo; loading the profile usually adds a little more. */
        const val LOGO_MS = 700L
    }

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_splash)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        handler.postDelayed({ Router.route(this) }, LOGO_MS)
    }

    override fun onDestroy() {
        // Leaving during the splash must not reopen the app a moment later.
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
