package com.nexi.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.nexi.app.R
import com.nexi.app.data.Note
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Connects the note list to the CardView rows in the RecyclerView. */
class NoteAdapter(
    private val onOpen: (Note) -> Unit,
    private val onDelete: (Note) -> Unit
) : RecyclerView.Adapter<NoteAdapter.NoteViewHolder>() {

    private var items: List<Note> = ArrayList()
    private val dateFormat = SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault())

    class NoteViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvTitle)
        val tvContent: TextView = view.findViewById(R.id.tvContent)
        val tvUpdated: TextView = view.findViewById(R.id.tvUpdated)
        val btnDelete: View = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_note, parent, false)
        return NoteViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        val note = items[position]
        holder.tvTitle.text = note.title
        holder.tvContent.text = note.content
        holder.tvUpdated.text = "Updated ${dateFormat.format(Date(note.updatedAt))}"
        holder.itemView.setOnClickListener { onOpen(note) }
        holder.btnDelete.setOnClickListener { onDelete(note) }
    }

    fun submit(newItems: List<Note>) {
        items = newItems
        notifyDataSetChanged()
    }
}
