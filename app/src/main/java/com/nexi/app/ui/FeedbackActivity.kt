package com.nexi.app.ui

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.nexi.app.R
import com.nexi.app.data.FeedbackRepo

/** Sends feedback to the Realtime Database and shows earlier messages in a ListView. */
class FeedbackActivity : AppCompatActivity() {

    private lateinit var etMessage: EditText
    private lateinit var btnSend: Button
    private lateinit var tvStatus: TextView
    private lateinit var adapter: ArrayAdapter<String>
    private var stopListening: () -> Unit = {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_feedback)

        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)
        tvStatus = findViewById(R.id.tvFeedbackStatus)
        adapter = ArrayAdapter(this, R.layout.item_feedback, ArrayList<String>())
        findViewById<ListView>(R.id.lvFeedback).adapter = adapter

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        btnSend.setOnClickListener { send() }
    }

    override fun onStart() {
        super.onStart()
        stopListening = FeedbackRepo.listen { items, error ->
            adapter.clear()
            adapter.addAll(items.map { it.message })
            tvStatus.text = when {
                error != null -> error
                items.isEmpty() -> "You have not sent any feedback yet."
                else -> "Messages sent: ${items.size}"
            }
        }
    }

    override fun onStop() {
        stopListening()
        super.onStop()
    }

    private fun send() {
        val message = etMessage.text.toString().trim()
        if (message.isEmpty()) {
            etMessage.error = "Write your feedback first"
            return
        }
        if (!isOnline()) {
            toast("No internet connection")
            return
        }
        btnSend.isEnabled = false
        FeedbackRepo.send(message) { error ->
            btnSend.isEnabled = true
            if (error == null) etMessage.setText("")
            toast(error ?: "Feedback sent. Thank you!")
        }
    }
}
