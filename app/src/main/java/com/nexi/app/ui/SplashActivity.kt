package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import com.nexi.app.R
import com.nexi.app.data.FirebaseRepo

/** Animated splash screen. Checks the login state, then opens Home or Login. */
class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val fadeUp = AnimationUtils.loadAnimation(this, R.anim.fade_up)
        findViewById<View>(R.id.imgLogo)
            .startAnimation(AnimationUtils.loadAnimation(this, R.anim.splash_logo))
        findViewById<View>(R.id.tvAppName).startAnimation(fadeUp)
        findViewById<View>(R.id.tvTagline).startAnimation(fadeUp)

        handler.postDelayed({
            val next = if (FirebaseRepo.isSignedIn()) MainActivity::class.java
            else LoginActivity::class.java
            startActivity(Intent(this, next))
            finish()
        }, 1800)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
