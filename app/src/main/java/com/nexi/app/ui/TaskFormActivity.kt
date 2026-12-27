package com.nexi.app.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.nexi.app.R
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.data.Task
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Use Case 2 — adds a task, or edits one when the Intent carries a task id. */
class TaskFormActivity : AppCompatActivity() {

    private lateinit var etTitle: EditText
    private lateinit var etDescription: EditText
    private lateinit var tvPickDate: TextView
    private lateinit var rgPriority: RadioGroup
    private lateinit var btnSave: Button

    private var taskId = ""
    private var dueDate = ""
    private val dateFormat = SimpleDateFormat("d MMM yyyy", Locale.ENGLISH)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task_form)

        etTitle = findViewById(R.id.etTitle)
        etDescription = findViewById(R.id.etDescription)
        tvPickDate = findViewById(R.id.tvPickDate)
        rgPriority = findViewById(R.id.rgPriority)
        btnSave = findViewById(R.id.btnSave)

        taskId = intent.getStringExtra(Extras.TASK_ID) ?: ""
        if (taskId.isNotEmpty()) fillForm()
        dueDate = savedInstanceState?.getString(Extras.DUE_DATE) ?: dueDate
        if (dueDate.isNotEmpty()) tvPickDate.text = dueDate

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        tvPickDate.setOnClickListener { pickDate() }
        btnSave.setOnClickListener { save() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(Extras.DUE_DATE, dueDate)
    }

    private fun fillForm() {
        findViewById<TextView>(R.id.tvHeader).text = "Edit Task"
        btnSave.text = "Save changes"
        etTitle.setText(intent.getStringExtra(Extras.TITLE))
        etDescription.setText(intent.getStringExtra(Extras.DESCRIPTION))
        dueDate = intent.getStringExtra(Extras.DUE_DATE) ?: ""
        rgPriority.check(
            when (intent.getStringExtra(Extras.PRIORITY)) {
                "High" -> R.id.rbHigh
                "Low" -> R.id.rbLow
                else -> R.id.rbMedium
            }
        )
    }

    private fun pickDate() {
        val calendar = Calendar.getInstance()
        try {
            dateFormat.parse(dueDate)?.let { calendar.time = it }
        } catch (e: Exception) {
            // No date chosen yet, so the picker opens on today.
        }
        DatePickerDialog(
            this,
            { _, year, month, day ->
                calendar.set(year, month, day)
                dueDate = dateFormat.format(calendar.time)
                tvPickDate.text = dueDate
                tvPickDate.error = null
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun save() {
        val title = etTitle.text.toString().trim()
        val description = etDescription.text.toString().trim()
        if (title.isEmpty()) {
            etTitle.error = "Enter a task title"
            return
        }
        if (dueDate.isEmpty()) {
            tvPickDate.error = "Choose a due date"
            toast("Choose a due date")
            return
        }
        val priority = when (rgPriority.checkedRadioButtonId) {
            R.id.rbHigh -> "High"
            R.id.rbLow -> "Low"
            else -> "Medium"
        }

        btnSave.isEnabled = false
        val offline = !isOnline()
        val onDone: (String?) -> Unit = { error ->
            if (error != null) {
                btnSave.isEnabled = true
                toast(error)
            } else if (!offline) {
                toast(if (taskId.isEmpty()) "Task added" else "Task updated")
                finish()
            }
        }

        if (taskId.isEmpty()) {
            FirebaseRepo.addTask(title, description, dueDate, priority, onDone)
        } else {
            val task = Task(
                id = taskId,
                title = title,
                description = description,
                dueDate = dueDate,
                priority = priority,
                isDone = intent.getBooleanExtra(Extras.IS_DONE, false)
            )
            FirebaseRepo.updateTask(task, onDone)
        }

        if (offline) {
            toast("Saved offline. It will sync when you reconnect.")
            finish()
        }
    }
}
