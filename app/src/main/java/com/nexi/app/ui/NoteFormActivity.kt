package com.nexi.app.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.nexi.app.R
import com.nexi.app.data.FirebaseRepo

/** Use Case 3 — writes a new note, or opens a saved one to read, edit or delete. */
class NoteFormActivity : AppCompatActivity() {

    private lateinit var etTitle: EditText
    private lateinit var etContent: EditText
    private lateinit var btnSave: Button
    private var noteId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_note_form)

        etTitle = findViewById(R.id.etTitle)
        etContent = findViewById(R.id.etContent)
        btnSave = findViewById(R.id.btnSave)
        val btnDelete = findViewById<Button>(R.id.btnDelete)

        noteId = intent.getStringExtra(Extras.NOTE_ID) ?: ""
        if (noteId.isNotEmpty()) {
            findViewById<TextView>(R.id.tvHeader).text = "Edit Note"
            btnSave.text = "Save changes"
            etTitle.setText(intent.getStringExtra(Extras.TITLE))
            etContent.setText(intent.getStringExtra(Extras.CONTENT))
            btnDelete.visibility = View.VISIBLE
        }

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        btnSave.setOnClickListener { save() }
        btnDelete.setOnClickListener { confirmDelete() }
    }

    private fun save() {
        val title = etTitle.text.toString().trim()
        val content = etContent.text.toString().trim()
        if (title.isEmpty()) {
            etTitle.error = "Enter a note title"
            return
        }
        if (content.isEmpty()) {
            etContent.error = "Write something in the note"
            return
        }

        btnSave.isEnabled = false
        val offline = !isOnline()
        val onDone: (String?) -> Unit = { error ->
            if (error != null) {
                btnSave.isEnabled = true
                toast(error)
            } else if (!offline) {
                toast(if (noteId.isEmpty()) "Note added" else "Note updated")
                finish()
            }
        }

        if (noteId.isEmpty()) FirebaseRepo.addNote(title, content, onDone)
        else FirebaseRepo.updateNote(noteId, title, content, onDone)

        if (offline) {
            toast("Saved offline. It will sync when you reconnect.")
            finish()
        }
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setTitle("Delete note")
            .setMessage("Delete this note? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                val appContext = applicationContext
                FirebaseRepo.deleteNote(noteId) { error ->
                    appContext.toast(error ?: "Note deleted")
                }
                finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
