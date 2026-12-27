package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.nexi.app.R
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.data.Prefs

/** Use Case 1 — log in with Firebase Authentication. */
class LoginActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var cbRemember: CheckBox
    private lateinit var btnLogin: Button
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        cbRemember = findViewById(R.id.cbRemember)
        btnLogin = findViewById(R.id.btnLogin)
        prefs = Prefs(this)

        etEmail.setText(prefs.rememberedEmail)
        cbRemember.isChecked = prefs.rememberedEmail.isNotEmpty()

        btnLogin.setOnClickListener { attemptLogin() }
        findViewById<TextView>(R.id.tvGoRegister).setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            intent.putExtra(Extras.EMAIL, etEmail.text.toString().trim())
            startActivity(intent)
        }
    }

    private fun attemptLogin() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Enter a valid email address"
            return
        }
        if (password.isEmpty()) {
            etPassword.error = "Enter your password"
            return
        }

        setBusy(true)
        FirebaseRepo.login(
            email, password,
            onSuccess = {
                prefs.rememberedEmail = if (cbRemember.isChecked) email else ""
                toast("Logged in")
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            },
            onError = { message ->
                setBusy(false)
                toast(message)
            }
        )
    }

    private fun setBusy(busy: Boolean) {
        btnLogin.isEnabled = !busy
        btnLogin.text = if (busy) "Logging in…" else "Log in"
    }
}
