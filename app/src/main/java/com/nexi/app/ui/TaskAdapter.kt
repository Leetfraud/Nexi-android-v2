package com.nexi.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.nexi.app.R
import com.nexi.app.data.Task

/** Connects the task list to the CardView rows in the RecyclerView. */
class TaskAdapter(
    private val onOpen: (Task) -> Unit,
    private val onToggle: (Task, Boolean) -> Unit,
    private val onDelete: (Task) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    private var items: List<Task> = ArrayList()

    class TaskViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cbDone: CheckBox = view.findViewById(R.id.cbDone)
        val tvTitle: TextView = view.findViewById(R.id.tvTitle)
        val tvDesc: TextView = view.findViewById(R.id.tvDesc)
        val tvPriority: TextView = view.findViewById(R.id.tvPriority)
        val tvDue: TextView = view.findViewById(R.id.tvDue)
        val btnDelete: View = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = items[position]

        holder.tvTitle.text = task.title
        holder.tvTitle.alpha = if (task.isDone) 0.5f else 1f
        holder.tvDesc.text = task.description
        holder.tvDesc.visibility = if (task.description.isBlank()) View.GONE else View.VISIBLE
        holder.tvDue.text = if (task.dueDate.isBlank()) "No due date" else "Due ${task.dueDate}"
        holder.tvPriority.text = task.priority
        holder.tvPriority.setTextColor(
            holder.itemView.context.getColor(
                when (task.priority) {
                    "High" -> R.color.nexi_danger
                    "Low" -> R.color.nexi_text_muted
                    else -> R.color.nexi_warning
                }
            )
        )

        // Rows are reused, so remove the old listener before setting the checkbox.
        holder.cbDone.setOnCheckedChangeListener(null)
        holder.cbDone.isChecked = task.isDone
        holder.cbDone.setOnCheckedChangeListener { _, checked -> onToggle(task, checked) }

        holder.itemView.setOnClickListener { onOpen(task) }
        holder.btnDelete.setOnClickListener { onDelete(task) }
    }

    fun submit(newItems: List<Task>) {
        items = newItems
        notifyDataSetChanged()
    }
}
