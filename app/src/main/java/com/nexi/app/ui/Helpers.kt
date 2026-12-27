package com.nexi.app.ui

import android.content.Context
import android.net.ConnectivityManager
import android.widget.Toast

/** Keys for the data passed between screens with putExtra() / getStringExtra(). */
object Extras {
    const val EMAIL = "email"
    const val USER_NAME = "user_name"
    const val TASK_ID = "task_id"
    const val NOTE_ID = "note_id"
    const val TITLE = "title"
    const val DESCRIPTION = "description"
    const val CONTENT = "content"
    const val DUE_DATE = "due_date"
    const val PRIORITY = "priority"
    const val IS_DONE = "is_done"
}

fun Context.toast(message: String) =
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

/**
 * Firestore keeps offline changes on the phone and sends them later, but its success
 * callback waits for the server. Screens use this to avoid waiting when offline.
 */
fun Context.isOnline(): Boolean {
    val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    return manager.activeNetwork != null
}
