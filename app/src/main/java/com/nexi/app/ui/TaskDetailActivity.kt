package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.nexi.app.R
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.data.Task

/** Use Case 2 — shows one task, received from the list through the Intent. */
class TaskDetailActivity : AppCompatActivity() {

    private lateinit var task: Task

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task_detail)

        task = Task(
            id = intent.getStringExtra(Extras.TASK_ID) ?: "",
            title = intent.getStringExtra(Extras.TITLE) ?: "",
            description = intent.getStringExtra(Extras.DESCRIPTION) ?: "",
            dueDate = intent.getStringExtra(Extras.DUE_DATE) ?: "",
            priority = intent.getStringExtra(Extras.PRIORITY) ?: "Medium",
            isDone = intent.getBooleanExtra(Extras.IS_DONE, false)
        )
        if (task.id.isEmpty()) {
            finish()
            return
        }
        showTask()

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnEdit).setOnClickListener { openEditScreen() }
        findViewById<View>(R.id.btnDelete).setOnClickListener { confirmDelete() }
        findViewById<View>(R.id.btnToggle).setOnClickListener { toggleDone() }
    }

    /** Runs again after the edit screen closes, so the new values appear. */
    override fun onResume() {
        super.onResume()
        if (task.id.isEmpty()) return
        FirebaseRepo.getTask(task.id) { fresh ->
            if (fresh != null) {
                task = fresh
                showTask()
            }
        }
    }

    private fun showTask() {
        findViewById<TextView>(R.id.tvTitle).text = task.title
        findViewById<TextView>(R.id.tvDescription).text =
            task.description.ifBlank { "No description" }
        findViewById<TextView>(R.id.tvDueDate).text = task.dueDate.ifBlank { "No due date" }
        findViewById<TextView>(R.id.tvPriority).text = task.priority
        findViewById<TextView>(R.id.tvStatus).text = if (task.isDone) "Completed" else "Pending"
        findViewById<Button>(R.id.btnToggle).text =
            if (task.isDone) "Mark as pending" else "Mark as completed"
    }

    private fun toggleDone() {
        task.isDone = !task.isDone
        showTask()
        val message = if (task.isDone) "Task completed" else "Task reopened"
        FirebaseRepo.setTaskDone(task.id, task.isDone) { error -> toast(error ?: message) }
    }

    private fun openEditScreen() {
        val intent = Intent(this, TaskFormActivity::class.java)
        intent.putExtra(Extras.TASK_ID, task.id)
        intent.putExtra(Extras.TITLE, task.title)
        intent.putExtra(Extras.DESCRIPTION, task.description)
        intent.putExtra(Extras.DUE_DATE, task.dueDate)
        intent.putExtra(Extras.PRIORITY, task.priority)
        intent.putExtra(Extras.IS_DONE, task.isDone)
        startActivity(intent)
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setTitle("Delete task")
            .setMessage("Delete \"${task.title}\"? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                val appContext = applicationContext
                FirebaseRepo.deleteTask(task.id) { error ->
                    appContext.toast(error ?: "Task deleted")
                }
                finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
