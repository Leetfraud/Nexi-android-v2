package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.nexi.app.R
import com.nexi.app.data.FirebaseRepo

/** Use Case 1 — create an account with Firebase Authentication. */
class RegisterActivity : AppCompatActivity() {

    private lateinit var etName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirm: EditText
    private lateinit var btnRegister: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirm = findViewById(R.id.etConfirm)
        btnRegister = findViewById(R.id.btnRegister)

        // Email already typed on the login screen
        etEmail.setText(intent.getStringExtra(Extras.EMAIL))

        btnRegister.setOnClickListener { attemptRegister() }
        findViewById<TextView>(R.id.tvGoLogin).setOnClickListener { finish() }
    }

    private fun attemptRegister() {
        val name = etName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        if (name.isEmpty()) {
            etName.error = "Enter your name"
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Enter a valid email address"
            return
        }
        if (password.length < 6) {
            etPassword.error = "Use at least 6 characters"
            return
        }
        if (password != etConfirm.text.toString()) {
            etConfirm.error = "Passwords do not match"
            return
        }

        setBusy(true)
        FirebaseRepo.register(
            name, email, password,
            onSuccess = {
                toast("Account created")
                val intent = Intent(this, MainActivity::class.java)
                intent.putExtra(Extras.USER_NAME, name)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            },
            onError = { message ->
                setBusy(false)
                toast(message)
            }
        )
    }

    private fun setBusy(busy: Boolean) {
        btnRegister.isEnabled = !busy
        btnRegister.text = if (busy) "Creating account…" else "Sign Up"
    }
}
