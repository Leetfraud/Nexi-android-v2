package com.nexi.app.data

import android.util.Log
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

/**
 * Feedback messages, stored in the Firebase Realtime Database:
 *   feedback/{uid}/{pushId}    message, createdAt
 *
 * database.rules.json lets each user reach only their own messages.
 */
object FeedbackRepo {

    private const val TAG = "FeedbackRepo"

    // Shown in Firebase Console > Realtime Database > Data. If the database was
    // created outside the United States location, copy its address here.
    private const val DATABASE_URL = "https://nexi-7d0d7-default-rtdb.firebaseio.com"

    private fun myFeedback(): DatabaseReference? {
        val uid = FirebaseRepo.currentUserId() ?: return null
        return try {
            FirebaseDatabase.getInstance(DATABASE_URL).getReference("feedback").child(uid)
        } catch (e: Exception) {
            Log.e(TAG, "Realtime Database is not available", e)
            null
        }
    }

    fun send(message: String, onDone: (String?) -> Unit) {
        val ref = myFeedback() ?: return onDone("Feedback is not available")
        val values = hashMapOf<String, Any>(
            "message" to message,
            "createdAt" to System.currentTimeMillis()
        )
        ref.push().setValue(values)
            .addOnSuccessListener { onDone(null) }
            .addOnFailureListener { onDone(it.localizedMessage ?: "Could not send feedback") }
    }

    /** Starts live updates and returns a function that stops them. */
    fun listen(onResult: (List<Feedback>, String?) -> Unit): () -> Unit {
        val ref = myFeedback()
        if (ref == null) {
            onResult(emptyList(), "Feedback is not available")
            return {}
        }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = ArrayList<Feedback>()
                for (child in snapshot.children) {
                    items.add(
                        Feedback(
                            id = child.key ?: "",
                            message = child.child("message").value?.toString() ?: "",
                            createdAt = child.child("createdAt").value as? Long ?: 0L
                        )
                    )
                }
                items.sortByDescending { it.createdAt }
                onResult(items, null)
            }

            override fun onCancelled(error: DatabaseError) {
                onResult(emptyList(), error.message)
            }
        }
        ref.addValueEventListener(listener)
        return { ref.removeEventListener(listener) }
    }
}
