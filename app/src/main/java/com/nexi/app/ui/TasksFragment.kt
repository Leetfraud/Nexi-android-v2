package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.ListenerRegistration
import com.nexi.app.R
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.data.Task

/** Use Case 2 — live task list with search and a status filter. */
class TasksFragment : Fragment(R.layout.fragment_tasks) {

    private lateinit var adapter: TaskAdapter
    private lateinit var etSearch: EditText
    private lateinit var rgFilter: RadioGroup
    private lateinit var tvSummary: TextView
    private lateinit var tvEmpty: TextView

    private var allTasks: List<Task> = ArrayList()
    private var listener: ListenerRegistration? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        etSearch = view.findViewById(R.id.etSearch)
        rgFilter = view.findViewById(R.id.rgFilter)
        tvSummary = view.findViewById(R.id.tvTaskSummary)
        tvEmpty = view.findViewById(R.id.tvEmpty)

        adapter = TaskAdapter(
            onOpen = { task -> openDetails(task) },
            onToggle = { task, checked ->
                FirebaseRepo.setTaskDone(task.id, checked) { error ->
                    context?.toast(error ?: if (checked) "Task completed" else "Task reopened")
                }
            },
            onDelete = { task -> confirmDelete(task) }
        )
        val rvTasks = view.findViewById<RecyclerView>(R.id.rvTasks)
        rvTasks.layoutManager = LinearLayoutManager(requireContext())
        rvTasks.adapter = adapter

        view.findViewById<View>(R.id.fabAdd).setOnClickListener {
            startActivity(Intent(requireContext(), TaskFormActivity::class.java))
        }

        rgFilter.setOnCheckedChangeListener { _, _ -> showTasks() }
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = showTasks()
        })
    }

    override fun onStart() {
        super.onStart()
        listener = FirebaseRepo.listenTasks { tasks, error ->
            if (error != null) {
                tvSummary.text = error
            } else {
                allTasks = tasks
                val done = tasks.count { it.isDone }
                tvSummary.text = "${tasks.size - done} pending · $done completed"
                showTasks()
            }
        }
    }

    override fun onStop() {
        listener?.remove()
        super.onStop()
    }

    private fun showTasks() {
        val search = etSearch.text.toString().trim()
        val visible = allTasks.filter { task ->
            val matchesStatus = when (rgFilter.checkedRadioButtonId) {
                R.id.rbPending -> !task.isDone
                R.id.rbDone -> task.isDone
                else -> true
            }
            matchesStatus && (task.title.contains(search, ignoreCase = true) ||
                task.description.contains(search, ignoreCase = true))
        }
        adapter.submit(visible)
        tvEmpty.visibility = if (visible.isEmpty()) View.VISIBLE else View.GONE
        tvEmpty.text = if (allTasks.isEmpty()) "No tasks yet.\nTap + to add your first one."
        else "No matching tasks."
    }

    private fun openDetails(task: Task) {
        val intent = Intent(requireContext(), TaskDetailActivity::class.java)
        intent.putExtra(Extras.TASK_ID, task.id)
        intent.putExtra(Extras.TITLE, task.title)
        intent.putExtra(Extras.DESCRIPTION, task.description)
        intent.putExtra(Extras.DUE_DATE, task.dueDate)
        intent.putExtra(Extras.PRIORITY, task.priority)
        intent.putExtra(Extras.IS_DONE, task.isDone)
        startActivity(intent)
    }

    private fun confirmDelete(task: Task) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete task")
            .setMessage("Delete \"${task.title}\"? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                FirebaseRepo.deleteTask(task.id) { error ->
                    context?.toast(error ?: "Task deleted")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
