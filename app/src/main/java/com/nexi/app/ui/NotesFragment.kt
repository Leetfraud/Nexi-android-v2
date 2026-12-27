package com.nexi.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.ListenerRegistration
import com.nexi.app.R
import com.nexi.app.data.FirebaseRepo
import com.nexi.app.data.Note

/** Use Case 3 — live list of notes. */
class NotesFragment : Fragment(R.layout.fragment_notes) {

    private lateinit var adapter: NoteAdapter
    private lateinit var tvSummary: TextView
    private lateinit var tvEmpty: TextView
    private var listener: ListenerRegistration? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tvSummary = view.findViewById(R.id.tvNoteSummary)
        tvEmpty = view.findViewById(R.id.tvEmpty)

        adapter = NoteAdapter(
            onOpen = { note -> openNote(note) },
            onDelete = { note -> confirmDelete(note) }
        )
        val rvNotes = view.findViewById<RecyclerView>(R.id.rvNotes)
        rvNotes.layoutManager = LinearLayoutManager(requireContext())
        rvNotes.adapter = adapter

        view.findViewById<View>(R.id.fabAdd).setOnClickListener {
            startActivity(Intent(requireContext(), NoteFormActivity::class.java))
        }
    }

    override fun onStart() {
        super.onStart()
        listener = FirebaseRepo.listenNotes { notes, error ->
            if (error != null) {
                tvSummary.text = error
            } else {
                adapter.submit(notes)
                tvSummary.text = if (notes.size == 1) "1 note saved" else "${notes.size} notes saved"
                tvEmpty.visibility = if (notes.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    override fun onStop() {
        listener?.remove()
        super.onStop()
    }

    private fun openNote(note: Note) {
        val intent = Intent(requireContext(), NoteFormActivity::class.java)
        intent.putExtra(Extras.NOTE_ID, note.id)
        intent.putExtra(Extras.TITLE, note.title)
        intent.putExtra(Extras.CONTENT, note.content)
        startActivity(intent)
    }

    private fun confirmDelete(note: Note) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete note")
            .setMessage("Delete \"${note.title}\"? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                FirebaseRepo.deleteNote(note.id) { error ->
                    context?.toast(error ?: "Note deleted")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
